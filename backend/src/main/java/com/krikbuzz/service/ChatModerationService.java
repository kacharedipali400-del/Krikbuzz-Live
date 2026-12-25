
package com.krikbuzz.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;
import java.util.Locale;

@Service
public class ChatModerationService {

    @Value("${GEMINI_API_KEY:}")
    private String geminiApiKey;

    private static final String[] BLOCKED_WORDS = {
        "abuseword1",
        "abuseword2",
        "threat",
        "stupid",
        "useless"
    };

    public boolean isAllowed(String message) {

        if (message == null || message.isBlank()) {
            return false;
        }

        if (geminiApiKey == null || geminiApiKey.isBlank()) {
            return fallbackModeration(message);
        }

        try {
            String url =
                "https://generativelanguage.googleapis.com/v1beta/models/"
                + "gemini-3.5-flash-lite:generateContent";

            String prompt =
                "You are a chat moderation system for a cricket app. "
                + "Check this user message for abusive language, "
                + "personal harassment, threats, hate speech or harmful content. "
                + "Normal cricket discussions and friendly conversations are allowed. "
                + "Reply with only ALLOW or BLOCK. "
                + "Message: " + message;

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
                    url, entity, Map.class
                );

            Map responseBody = response.getBody();

            List candidates =
                (List) responseBody.get("candidates");

            Map candidate = (Map) candidates.get(0);
            Map content = (Map) candidate.get("content");
            List parts = (List) content.get("parts");
            Map part = (Map) parts.get(0);

            String result =
                String.valueOf(part.get("text"))
                    .trim()
                    .toUpperCase(Locale.ROOT);

            boolean allowed = result.startsWith("ALLOW");

            System.out.println(
                "Gemini Chat Moderation: "
                + (allowed ? "ALLOWED" : "BLOCKED")
            );

            return allowed;

        } catch (Exception e) {

            System.out.println(
                "Gemini Moderation error: " + e.getMessage()
            );

            return fallbackModeration(message);
        }
    }

    private boolean fallbackModeration(String message) {

        String text = message.toLowerCase(Locale.ROOT);

        for (String word : BLOCKED_WORDS) {
            if (text.contains(word)) {
                return false;
            }
        }

        return true;
    }
}
