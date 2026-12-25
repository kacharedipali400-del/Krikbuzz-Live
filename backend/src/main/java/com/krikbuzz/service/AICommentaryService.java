
package com.krikbuzz.service;

import com.krikbuzz.entity.AICommentary;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.repository.AICommentaryRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpEntity;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

@Service
public class AICommentaryService {

    private final AICommentaryRepository repository;
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${GEMINI_API_KEY:}")
    private String geminiApiKey;

    public AICommentaryService(AICommentaryRepository repository) {
        this.repository = repository;
    }

    @Async
    public void generateCommentary(Ball ball) {

        if (repository.existsByBallId(ball.getId())) {
            return;
        }

        String commentary;

        try {
            if (geminiApiKey == null || geminiApiKey.isBlank()) {
                throw new IllegalStateException("Gemini API key is missing");
            }

            String prompt = "You are a professional cricket commentator. "
                    + "Write one exciting, short cricket commentary sentence. "
                    + "Do not invent match facts. "
                    + "Runs scored on this ball: " + ball.getRuns()
                    + ". Event: " + ball.getEvent()
                    + ". Over: " + ball.getOverNumber()
                    + ". Ball: " + ball.getBallNumber() + ".";

            String url =
                    "https://generativelanguage.googleapis.com/v1beta/models/"
                    + "gemini-3.5-flash-lite:generateContent";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("x-goog-api-key", geminiApiKey);

            Map<String, Object> requestBody = Map.of(
                    "contents", List.of(
                            Map.of(
                                    "parts", List.of(
                                            Map.of("text", prompt)
                                    )
                            )
                    )
            );

            HttpEntity<Map<String, Object>> request =
                    new HttpEntity<>(requestBody, headers);

            ResponseEntity<Map> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    request,
                    Map.class
            );

            Map responseBody = response.getBody();

            List candidates = (List) responseBody.get("candidates");
            Map candidate = (Map) candidates.get(0);
            Map content = (Map) candidate.get("content");
            List parts = (List) content.get("parts");
            Map part = (Map) parts.get(0);

            commentary = String.valueOf(part.get("text")).trim();

            System.out.println("Gemini AI Commentary: " + commentary);

        } catch (Exception e) {

            System.err.println(
                    "Gemini API error: " + e.getMessage()
            );

            commentary = "Ball update: " + ball.getRuns()
                    + " run(s) scored. Event: " + ball.getEvent();
        }

        AICommentary ai = new AICommentary();
        ai.setMatchId(ball.getMatchId());
        ai.setBallId(ball.getId());
        ai.setCommentary(commentary);

        repository.save(ai);
    }
}
