
package com.krikbuzz.controller;

import com.krikbuzz.entity.Ball;
import com.krikbuzz.repository.BallRepository;

import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/matches/{matchId}/balls")
public class BallController {

    private final BallRepository ballRepository;

    public BallController(BallRepository ballRepository) {
        this.ballRepository = ballRepository;
    }

    @GetMapping
    public Map<String, List<Ball>> getBalls(
            @PathVariable Long matchId,
            @RequestParam(defaultValue = "0") Long since) {

        List<Ball> balls = ballRepository
                .findByMatchIdAndSeqGreaterThanOrderBySeqAsc(matchId, since);

        return Map.of("balls", balls);
    }
}
