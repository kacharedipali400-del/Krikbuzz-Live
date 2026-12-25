package com.krikbuzz.controller;

import com.krikbuzz.entity.ChatMessage;
import com.krikbuzz.repository.ChatRepository;
import com.krikbuzz.repository.UserRepository;
import com.krikbuzz.service.ChatModerationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.ArrayDeque;

@RestController
@RequestMapping("/api/matches/{matchId}/chat")
public class ChatController {

    private final ChatRepository chatRepository;
    private final UserRepository userRepository;
    private final ChatModerationService moderationService;

    private final Map<Long, ArrayDeque<Long>> messageTimes = new ConcurrentHashMap<>();

    public ChatController(ChatRepository chatRepository,
                          UserRepository userRepository,
                          ChatModerationService moderationService) {
        this.chatRepository = chatRepository;
        this.userRepository = userRepository;
        this.moderationService = moderationService;
    }

    @PostMapping
    public ChatMessage sendMessage(
            @PathVariable Long matchId,
            @RequestBody Map<String, String> request,
            Authentication authentication) {

        String email = authentication.getName();

        var user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "User not found"));

        String message = request.get("text");

        if (message == null || message.isBlank() || message.length() > 1000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid message");
        }

        if (!moderationService.isAllowed(message)) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY, "Message blocked by moderation");
        }

        long now = System.currentTimeMillis();

        ArrayDeque<Long> times = messageTimes.computeIfAbsent(
                user.getId(), key -> new ArrayDeque<>());

        synchronized (times) {
            while (!times.isEmpty() && now - times.peekFirst() >= 10000) {
                times.pollFirst();
            }

            if (times.size() >= 5) {
                throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS, "Maximum 5 messages per 10 seconds");
            }

            times.addLast(now);
        }

        ChatMessage chat = new ChatMessage();
        chat.setMatchId(matchId);
        chat.setUserId(user.getId());
        chat.setUserName(user.getName());
        chat.setMessage(message);

        return chatRepository.save(chat);
    }

    @GetMapping
    public List<ChatMessage> getMessages(@PathVariable Long matchId) {
        return chatRepository.findByMatchIdOrderByCreatedAtAsc(matchId);
    }
}