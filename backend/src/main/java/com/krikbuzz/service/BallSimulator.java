
package com.krikbuzz.service;

import com.krikbuzz.entity.Ball;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.config.LiveWebSocketHandler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class BallSimulator {

    private final BallRepository ballRepository;
    private final MatchRepository matchRepository;
    private final LiveWebSocketHandler liveWebSocketHandler;
    private final AICommentaryService aiCommentaryService;
    private final PredictionScoringService predictionScoringService;

    private long sequence = 0;
    private int ballNumber = 0;

    public BallSimulator(
            BallRepository ballRepository,
            MatchRepository matchRepository,
            LiveWebSocketHandler liveWebSocketHandler,
            AICommentaryService aiCommentaryService,
            PredictionScoringService predictionScoringService) {

        this.ballRepository = ballRepository;
        this.matchRepository = matchRepository;
        this.liveWebSocketHandler = liveWebSocketHandler;
        this.aiCommentaryService = aiCommentaryService;
        this.predictionScoringService = predictionScoringService;
    }

    @jakarta.annotation.PostConstruct
    public void initializeSequence() {
        var lastBall = ballRepository.findTopByMatchIdOrderBySeqDesc(1L);

        if (lastBall != null) {
            sequence = lastBall.getSeq();
            ballNumber = (int) ballRepository.countByMatchId(1L);
        }
    }

    // Generate one ball every 10 seconds
    @Scheduled(fixedRate = 10000)
    public void generateBall() {

        var match = matchRepository.findById(1L).orElse(null);
        if (match == null) return;

        sequence++;
        ballNumber++;

        int[] runsArray = {1, 2, 0, 4, 1, 6, 0, 1, 2, 3};
        int runs = runsArray[(int) ((sequence - 1) % runsArray.length)];

        Ball ball = new Ball();
        ball.setMatchId(1L);
        ball.setSeq(sequence);
        ball.setInnings(1);
        ball.setOverNumber((ballNumber - 1) / 6);
        ball.setBallNumber(((ballNumber - 1) % 6) + 1);
        ball.setRuns(runs);
        ball.setExtraRuns(0);
        ball.setWickets(0);

        if (runs == 4) {
            ball.setEvent("FOUR");
        } else if (runs == 6) {
            ball.setEvent("SIX");
        } else if (runs == 0) {
            ball.setEvent("DOT");
        } else {
            ball.setEvent("RUN");
        }

        Ball savedBall = ballRepository.save(ball);

        match.setTotalRuns(match.getTotalRuns() + runs);
        match.setLegalBalls(match.getLegalBalls() + 1);
        matchRepository.save(match);

        liveWebSocketHandler.broadcast(savedBall);

        // Generate commentary in the background
        aiCommentaryService.generateCommentary(savedBall);

        // Score predictions after every completed over
        if (ballNumber % 6 == 0) {
            predictionScoringService.scoreCompletedOver(
                    1L, 1, (ballNumber / 6) - 1
            );
        }

        System.out.println("New ball generated! Seq: " + sequence);
    }
}
