package com.krikbuzz.repository;

import com.krikbuzz.entity.Prediction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PredictionRepository extends JpaRepository<Prediction, Long> {

    boolean existsByUserIdAndMatchIdAndInningsAndOverNumber(
            Long userId, Long matchId, Integer innings, Integer overNumber);

    List<Prediction> findByMatchIdAndInningsAndOverNumber(
            Long matchId, Integer innings, Integer overNumber);

    List<Prediction> findAllByOrderByPointsDesc();
}