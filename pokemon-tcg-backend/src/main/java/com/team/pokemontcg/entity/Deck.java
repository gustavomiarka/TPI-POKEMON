package com.team.pokemontcg.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "decks")
public class Deck {

    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "user_id", nullable = false, length = 36)
    private String userId;

    @Column(nullable = false, length = 100)
    private String name;

    @Lob
    @Column(name = "card_ids_json", nullable = false)
    private String cardIdsJson;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Deck() {}

    public Deck(String id, String userId, String name, String cardIdsJson) {
        this.id = id;
        this.userId = userId;
        this.name = name;
        this.cardIdsJson = cardIdsJson;
        this.createdAt = LocalDateTime.now();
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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCardIdsJson() {
        return cardIdsJson;
    }

    public void setCardIdsJson(String cardIdsJson) {
        this.cardIdsJson = cardIdsJson;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
