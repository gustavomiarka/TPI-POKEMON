package com.team.pokemontcg.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "match_history")
public class MatchHistory {

    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "p1_id", nullable = false, length = 36)
    private String p1Id;

    @Column(name = "p1_username", nullable = false, length = 50)
    private String p1Username;

    @Column(name = "p2_id", nullable = false, length = 36)
    private String p2Id;

    @Column(name = "p2_username", nullable = false, length = 50)
    private String p2Username;

    @Column(name = "winner_id", length = 36)
    private String winnerId;

    @Column(name = "winner_username", length = 50)
    private String winnerUsername;

    @Column(name = "p1_deck_name", length = 100)
    private String p1DeckName;

    @Column(name = "p2_deck_name", length = 100)
    private String p2DeckName;

    @Column(name = "turn_number")
    private int turnNumber;

    @Column(name = "ended_at")
    private LocalDateTime endedAt = LocalDateTime.now();

    public MatchHistory() {}

    public MatchHistory(String id, String p1Id, String p1Username, String p2Id, String p2Username,
                        String winnerId, String winnerUsername, String p1DeckName, String p2DeckName, int turnNumber) {
        this.id = id;
        this.p1Id = p1Id;
        this.p1Username = p1Username;
        this.p2Id = p2Id;
        this.p2Username = p2Username;
        this.winnerId = winnerId;
        this.winnerUsername = winnerUsername;
        this.p1DeckName = p1DeckName;
        this.p2DeckName = p2DeckName;
        this.turnNumber = turnNumber;
        this.endedAt = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getP1Id() {
        return p1Id;
    }

    public void setP1Id(String p1Id) {
        this.p1Id = p1Id;
    }

    public String getP1Username() {
        return p1Username;
    }

    public void setP1Username(String p1Username) {
        this.p1Username = p1Username;
    }

    public String getP2Id() {
        return p2Id;
    }

    public void setP2Id(String p2Id) {
        this.p2Id = p2Id;
    }

    public String getP2Username() {
        return p2Username;
    }

    public void setP2Username(String p2Username) {
        this.p2Username = p2Username;
    }

    public String getWinnerId() {
        return winnerId;
    }

    public void setWinnerId(String winnerId) {
        this.winnerId = winnerId;
    }

    public String getWinnerUsername() {
        return winnerUsername;
    }

    public void setWinnerUsername(String winnerUsername) {
        this.winnerUsername = winnerUsername;
    }

    public String getP1DeckName() {
        return p1DeckName;
    }

    public void setP1DeckName(String p1DeckName) {
        this.p1DeckName = p1DeckName;
    }

    public String getP2DeckName() {
        return p2DeckName;
    }

    public void setP2DeckName(String p2DeckName) {
        this.p2DeckName = p2DeckName;
    }

    public int getTurnNumber() {
        return turnNumber;
    }

    public void setTurnNumber(int turnNumber) {
        this.turnNumber = turnNumber;
    }

    public LocalDateTime getEndedAt() {
        return endedAt;
    }

    public void setEndedAt(LocalDateTime endedAt) {
        this.endedAt = endedAt;
    }
}
