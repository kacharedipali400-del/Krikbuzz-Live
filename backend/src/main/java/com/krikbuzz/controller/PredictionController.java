
package com.krikbuzz.controller;

import com.krikbuzz.entity.Match;
import com.krikbuzz.entity.Prediction;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.repository.PredictionRepository;
import com.krikbuzz.repository.UserRepository;
import com.krikbuzz.service.PredictionScoringService;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/matches/{matchId}")
public class PredictionController {

    private final PredictionRepository predictionRepository;
    private final UserRepository userRepository;
    private final MatchRepository matchRepository;
    private final PredictionScoringService predictionScoringService;

    public PredictionController(
            PredictionRepository predictionRepository,
            UserRepository userRepository,
            MatchRepository matchRepository,
            PredictionScoringService predictionScoringService) {

        this.predictionRepository = predictionRepository;
        this.userRepository = userRepository;
        this.matchRepository = matchRepository;
        this.predictionScoringService = predictionScoringService;
    }

    @PostMapping("/predictions")
    public Prediction submitPrediction(
            @PathVariable Long matchId,
            @RequestBody Map<String, Object> request,
            Authentication authentication) {

        String email = authentication.getName();

        var user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "User not found"));

        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Match not found"));

        if (request.get("innings") == null ||
                request.get("over") == null ||
                request.get("bucket") == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Missing prediction details");
        }

        Integer innings = ((Number) request.get("innings")).intValue();
        Integer over = ((Number) request.get("over")).intValue();
        String bucket = (String) request.get("bucket");

        if (innings <= 0 || over < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid innings or over");
        }

        if (!List.of("0-5", "6-10", "11+").contains(bucket)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid prediction bucket");
        }

        if (!innings.equals(match.getInnings())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid innings");
        }

        int legalBalls = match.getLegalBalls();
        int currentOver = legalBalls / 6;
        int ballsInCurrentOver = legalBalls % 6;

        int expectedOver = ballsInCurrentOver == 0
                ? currentOver
                : currentOver + 1;

        if (over != expectedOver) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Prediction is for the upcoming over only.");
        }

        if (predictionRepository
                .existsByUserIdAndMatchIdAndInningsAndOverNumber(
                        user.getId(), matchId, innings, over)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Prediction already submitted for this over.");
        }

        Prediction prediction = new Prediction();

        prediction.setUserId(user.getId());
        prediction.setMatchId(matchId);
        prediction.setInnings(innings);
        prediction.setOverNumber(over);
        prediction.setBucket(bucket);

        Prediction savedPrediction =
                predictionRepository.save(prediction);

        predictionScoringService.scoreCompletedOver(
                matchId, innings, over);

        return predictionRepository.findById(savedPrediction.getId())
                .orElse(savedPrediction);
    }

    @GetMapping("/leaderboard")
    public List<Prediction> getLeaderboard(
            @PathVariable Long matchId) {

        List<Prediction> predictions =
                predictionRepository.findAllByOrderByPointsDesc();

        Set<String> checkedOvers = new HashSet<>();

        for (Prediction prediction : predictions) {

            if (!prediction.getMatchId().equals(matchId)) {
                continue;
            }

            String key = prediction.getInnings()
                    + "-" + prediction.getOverNumber();

            if (checkedOvers.add(key)) {
                predictionScoringService.scoreCompletedOver(
                        prediction.getMatchId(),
                        prediction.getInnings(),
                        prediction.getOverNumber());
            }
        }

        return predictionRepository.findAllByOrderByPointsDesc()
                .stream()
                .filter(p -> p.getMatchId().equals(matchId))
                .toList();
    }
}
