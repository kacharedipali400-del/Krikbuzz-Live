
package com.krikbuzz.service;

import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.Prediction;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.PredictionRepository;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PredictionScoringService {

    private final BallRepository ballRepository;
    private final PredictionRepository predictionRepository;

    public PredictionScoringService(
            BallRepository ballRepository,
            PredictionRepository predictionRepository) {

        this.ballRepository = ballRepository;
        this.predictionRepository = predictionRepository;
    }

    public void scoreCompletedOver(
            Long matchId,
            Integer innings,
            Integer overNumber) {

        System.out.println(
                "Checking scoring for over: " + overNumber);

        List<Ball> balls =
                ballRepository.findByMatchIdAndInningsAndOverNumber(
                        matchId, innings, overNumber);

        System.out.println(
                "Balls found for this over: " + balls.size());

        if (balls.size() != 6) {
            System.out.println(
                    "Scoring skipped. Expected 6 balls.");
            return;
        }

        int totalRuns = balls.stream()
                .mapToInt(ball ->
                        ball.getRuns() + ball.getExtraRuns())
                .sum();

        String actualBucket;

        if (totalRuns <= 5) {
            actualBucket = "0-5";
        } else if (totalRuns <= 10) {
            actualBucket = "6-10";
        } else {
            actualBucket = "11+";
        }

        List<Prediction> predictions =
                predictionRepository.findByMatchIdAndInningsAndOverNumber(
                        matchId, innings, overNumber);

        for (Prediction prediction : predictions) {

            int points = calculatePoints(
                    prediction.getBucket(), actualBucket);

            prediction.setPoints(points);
        }

        predictionRepository.saveAll(predictions);

        System.out.println(
                "Over " + overNumber
                + " completed. Actual runs: " + totalRuns
                + ". Actual bucket: " + actualBucket);

        System.out.println(
                "Predictions scored: " + predictions.size());
    }

    private int calculatePoints(
            String predicted, String actual) {

        if (predicted.equals(actual)) {
            return 10;
        }

        int predictedIndex = bucketIndex(predicted);
        int actualIndex = bucketIndex(actual);

        if (predictedIndex == -1 || actualIndex == -1) {
            return 0;
        }

        if (Math.abs(predictedIndex - actualIndex) == 1) {
            return 3;
        }

        return 0;
    }

    private int bucketIndex(String bucket) {

        switch (bucket) {
            case "0-5":
                return 0;
            case "6-10":
                return 1;
            case "11+":
                return 2;
            default:
                return -1;
        }
    }
}
