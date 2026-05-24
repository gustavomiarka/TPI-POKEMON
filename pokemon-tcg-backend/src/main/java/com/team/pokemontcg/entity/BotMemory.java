package com.team.pokemontcg.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Entity to persist learned patterns about player playstyles.
 * Fully documented in English as required by rules.
 */
@Entity
@Table(name = "bot_memories", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"user_id", "metric_name"})
})
public class BotMemory {

    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "user_id", nullable = false, length = 36)
    private String userId;

    @Column(name = "metric_name", nullable = false, length = 50)
    private String metricName;

    @Column(name = "metric_value", nullable = false)
    private double metricValue;

    @Column(name = "last_updated")
    private LocalDateTime lastUpdated = LocalDateTime.now();

    public BotMemory() {}

    public BotMemory(String id, String userId, String metricName, double metricValue) {
        this.id = id;
        this.userId = userId;
        this.metricName = metricName;
        this.metricValue = metricValue;
        this.lastUpdated = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getMetricName() {
        return metricName;
    }

    public void setMetricName(String metricName) {
        this.metricName = metricName;
    }

    public double getMetricValue() {
        return metricValue;
    }

    public void setMetricValue(double metricValue) {
        this.metricValue = metricValue;
    }

    public LocalDateTime getLastUpdated() {
        return lastUpdated;
    }

    public void setLastUpdated(LocalDateTime lastUpdated) {
        this.lastUpdated = lastUpdated;
    }
}
