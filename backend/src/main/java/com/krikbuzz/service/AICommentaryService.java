package com.krikbuzz.service;

import com.krikbuzz.entity.AICommentary;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.repository.AICommentaryRepository;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class AICommentaryService {

    private final AICommentaryRepository repository;

    public AICommentaryService(AICommentaryRepository repository) {
        this.repository = repository;
    }

    @Async
    public void generateCommentary(Ball ball) {

        if (repository.existsByBallId(ball.getId())) {
            return;
        }

        String commentary;

        if (ball.getRuns() == 6) {
            commentary = "SIX! A powerful hit sends the ball over the boundary!";
        } else if (ball.getRuns() == 4) {
            commentary = "FOUR! Beautifully timed and placed to the boundary!";
        } else if (ball.getRuns() == 0) {
            commentary = "Dot ball! The bowler keeps the batter quiet.";
        } else {
            commentary = ball.getRuns() + " run(s) added to the scoreboard.";
        }

        AICommentary ai = new AICommentary();
        ai.setMatchId(ball.getMatchId());
        ai.setBallId(ball.getId());
        ai.setCommentary(commentary);

        repository.save(ai);
    }
}