package com.krikbuzz.repository;

import com.krikbuzz.entity.AICommentary;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AICommentaryRepository
        extends JpaRepository<AICommentary, Long> {

    List<AICommentary> findByMatchIdOrderByCreatedAtDesc(Long matchId);

    boolean existsByBallId(Long ballId);
}