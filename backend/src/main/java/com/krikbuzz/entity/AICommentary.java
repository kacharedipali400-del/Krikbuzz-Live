package com.krikbuzz.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "ai_commentary")
public class AICommentary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long matchId;
    private Long ballId;

    @Column(length = 500)
    private String commentary;

    private LocalDateTime createdAt;

    public AICommentary() {}

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getMatchId() { return matchId; }
    public Long getBallId() { return ballId; }
    public String getCommentary() { return commentary; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setMatchId(Long matchId) { this.matchId = matchId; }
    public void setBallId(Long ballId) { this.ballId = ballId; }
    public void setCommentary(String commentary) { this.commentary = commentary; }
}