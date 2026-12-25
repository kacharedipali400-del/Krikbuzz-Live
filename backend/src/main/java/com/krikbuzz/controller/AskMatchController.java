package com.krikbuzz.controller;

import com.krikbuzz.entity.Match;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.AICommentaryRepository;

import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/matches/{matchId}/ask")
public class AskMatchController {

    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;
    private final AICommentaryRepository commentaryRepository;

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
            return Map.of("answer", "Total recorded deliveries: " + totalBalls);
        }

        return Map.of("answer",
                "I cannot answer that from the available match data.");
    }
}