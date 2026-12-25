
package com.krikbuzz.controller;

import com.krikbuzz.entity.Match;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.AICommentaryRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/matches/{matchId}/ask")
public class AskMatchController {

    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;
    private final AICommentaryRepository commentaryRepository;

    @Value("${GEMINI_API_KEY:}")
    private String geminiApiKey;

    public AskMatchController(
            MatchRepository matchRepository,
            BallRepository ballRepository,
            AICommentaryRepository commentaryRepository) {

        this.matchRepository = matchRepository;
        this.ballRepository = ballRepository;
        this.commentaryRepository = commentaryRepository;
    }

    @PostMapping
    public Map<String, String> askQuestion(
            @PathVariable Long matchId,
            @RequestBody Map<String, String> request) {

        String question = request.get("question");

        if (question == null || question.isBlank()) {
            return Map.of("answer", "Please enter a question.");
        }

        Match match = matchRepository.findById(matchId).orElse(null);

        if (match == null) {
            return Map.of("answer", "I don't have data for this match.");
        }

        String q = question.toLowerCase();

        if (q.contains("score") || q.contains("runs")) {
            return Map.of("answer",
                    match.getTeamA() + " vs " + match.getTeamB()
                    + ": " + match.getTotalRuns() + "/"
                    + match.getWickets() + " after "
                    + (match.getLegalBalls() / 6) + "."
                    + (match.getLegalBalls() % 6) + " overs.");
        }

        if (q.contains("over")) {
            return Map.of("answer",
                    "Current overs: "
                    + (match.getLegalBalls() / 6) + "."
                    + (match.getLegalBalls() % 6));
        }

        if (q.contains("commentary")) {
            var latest = commentaryRepository
                    .findByMatchIdOrderByCreatedAtDesc(matchId);

            if (latest.isEmpty()) {
                return Map.of("answer", "No commentary is available yet.");
            }

            return Map.of("answer", latest.get(0).getCommentary());
        }

        if (q.contains("ball")) {
            long totalBalls = ballRepository.countByMatchId(matchId);
            return Map.of("answer",
                    "Total recorded deliveries: " + totalBalls);
        }

        return askGemini(question, match);
    }

    private Map<String, String> askGemini(
            String question, Match match) {

        if (geminiApiKey == null || geminiApiKey.isBlank()) {
            return Map.of("answer",
                    "AI service is not configured. Please try again later.");
        }

        try {
            String url =
                    "https://generativelanguage.googleapis.com/v1beta/models/"
                    + "gemini-3.5-flash-lite:generateContent";

            String prompt =
                    "You are a helpful cricket assistant for Krikbuzz Live. "
                    + "Answer the user's cricket question in simple English. "
                    + "Do not invent live match statistics. "
                    + "Current match: " + match.getTeamA()
                    + " vs " + match.getTeamB() + ". "
                    + "Current score: " + match.getTotalRuns()
                    + "/" + match.getWickets() + ". "
                    + "Overs: " + (match.getLegalBalls() / 6)
                    + "." + (match.getLegalBalls() % 6) + ". "
                    + "Question: " + question;

            Map<String, Object> body = Map.of(
                    "contents", List.of(
                            Map.of("parts", List.of(
                                    Map.of("text", prompt)
                            ))
                    )
            );

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("x-goog-api-key", geminiApiKey);

            HttpEntity<Map<String, Object>> entity =
                    new HttpEntity<>(body, headers);

            RestTemplate restTemplate = new RestTemplate();

            ResponseEntity<Map> response =
                    restTemplate.postForEntity(
                            url, entity, Map.class);

            Map responseBody = response.getBody();

            List candidates =
                    (List) responseBody.get("candidates");

            Map candidate = (Map) candidates.get(0);
            Map content = (Map) candidate.get("content");
            List parts = (List) content.get("parts");
            Map part = (Map) parts.get(0);

            String answer = String.valueOf(part.get("text"));

            System.out.println("Gemini Ask Match: " + answer);

            return Map.of("answer", answer);

        } catch (Exception e) {
            System.out.println("Gemini Ask Match error: "
                    + e.getMessage());

            return Map.of("answer",
                    "Sorry, AI is temporarily unavailable. Please try again.");
        }
    }
}
