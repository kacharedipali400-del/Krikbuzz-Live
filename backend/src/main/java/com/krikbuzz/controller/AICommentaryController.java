package com.krikbuzz.controller;

import com.krikbuzz.entity.AICommentary;
import com.krikbuzz.repository.AICommentaryRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/matches/{matchId}/commentary")
public class AICommentaryController {

    private final AICommentaryRepository repository;

    public AICommentaryController(AICommentaryRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<AICommentary> getCommentary(@PathVariable Long matchId) {
        return repository.findByMatchIdOrderByCreatedAtDesc(matchId);
    }
}