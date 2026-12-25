package com.krikbuzz.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "predictions")
public class Prediction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;
    private Long matchId;
    private Integer innings;
    private Integer overNumber;
    private String bucket;
    private Integer points = 0;
    private LocalDateTime createdAt;

    public Prediction() {}

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Long getMatchId() { return matchId; }
    public Integer getInnings() { return innings; }
    public Integer getOverNumber() { return overNumber; }
    public String getBucket() { return bucket; }
    public Integer getPoints() { return points; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setId(Long id) { this.id = id; }
    public void setUserId(Long userId) { this.userId = userId; }
    public void setMatchId(Long matchId) { this.matchId = matchId; }
    public void setInnings(Integer innings) { this.innings = innings; }
    public void setOverNumber(Integer overNumber) { this.overNumber = overNumber; }
    public void setBucket(String bucket) { this.bucket = bucket; }
    public void setPoints(Integer points) { this.points = points; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}