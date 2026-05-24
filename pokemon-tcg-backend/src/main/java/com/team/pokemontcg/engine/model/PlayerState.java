package com.team.pokemontcg.engine.model;

import java.util.ArrayList;
import java.util.List;

public class PlayerState {
    private final String playerId;
    private final String username;
    private final List<CardInstance> hand = new ArrayList<>();
    private final List<CardInstance> deck = new ArrayList<>();
    private final List<CardInstance> bench = new ArrayList<>();
    private final List<CardInstance> prizeCards = new ArrayList<>();
    private final List<CardInstance> discardPile = new ArrayList<>();
    private CardInstance activePokemon = null;
    private int mulliganCount = 0;

    // Turn flags
    private boolean attachedEnergyThisTurn = false;
    private boolean retreatedThisTurn = false;
    private boolean playedSupporterThisTurn = false;
    private boolean playedStadiumThisTurn = false;
    private boolean attackedThisTurn = false;

    public PlayerState(String playerId, String username) {
        this.playerId = playerId;
        this.username = username;
    }

    public String getPlayerId() {
        return playerId;
    }

    public String getUsername() {
        return username;
    }

    public List<CardInstance> getHand() {
        return hand;
    }

    public List<CardInstance> getDeck() {
        return deck;
    }

    public List<CardInstance> getBench() {
        return bench;
    }

    public List<CardInstance> getPrizeCards() {
        return prizeCards;
    }

    public List<CardInstance> getDiscardPile() {
        return discardPile;
    }

    public CardInstance getActivePokemon() {
        return activePokemon;
    }

    public void setActivePokemon(CardInstance activePokemon) {
        this.activePokemon = activePokemon;
    }

    public int getMulliganCount() {
        return mulliganCount;
    }

    public void incrementMulliganCount() {
        this.mulliganCount++;
    }

    public boolean hasAttachedEnergyThisTurn() {
        return attachedEnergyThisTurn;
    }

    public void setAttachedEnergyThisTurn(boolean attachedEnergyThisTurn) {
        this.attachedEnergyThisTurn = attachedEnergyThisTurn;
    }

    public boolean hasRetreatedThisTurn() {
        return retreatedThisTurn;
    }

    public void setRetreatedThisTurn(boolean retreatedThisTurn) {
        this.retreatedThisTurn = retreatedThisTurn;
    }

    public boolean hasPlayedSupporterThisTurn() {
        return playedSupporterThisTurn;
    }

    public void setPlayedSupporterThisTurn(boolean playedSupporterThisTurn) {
        this.playedSupporterThisTurn = playedSupporterThisTurn;
    }

    public boolean hasPlayedStadiumThisTurn() {
        return playedStadiumThisTurn;
    }

    public void setPlayedStadiumThisTurn(boolean playedStadiumThisTurn) {
        this.playedStadiumThisTurn = playedStadiumThisTurn;
    }

    public boolean hasAttackedThisTurn() {
        return attackedThisTurn;
    }

    public void setAttackedThisTurn(boolean attackedThisTurn) {
        this.attackedThisTurn = attackedThisTurn;
    }

    public void resetTurnFlags() {
        this.attachedEnergyThisTurn = false;
        this.retreatedThisTurn = false;
        this.playedSupporterThisTurn = false;
        this.playedStadiumThisTurn = false;
        this.attackedThisTurn = false;
    }

    // Helper methods
    public CardInstance drawCard() {
        if (deck.isEmpty()) {
            return null;
        }
        CardInstance card = deck.remove(0);
        hand.add(card);
        return card;
    }

    public void drawMultipleCards(int amount) {
        for (int i = 0; i < amount; i++) {
            drawCard();
        }
    }

    public CardInstance findCardInHand(String instanceId) {
        return hand.stream()
                .filter(c -> c.getInstanceId().equals(instanceId))
                .findFirst()
                .orElse(null);
    }

    public CardInstance findCardOnBench(String instanceId) {
        return bench.stream()
                .filter(c -> c.getInstanceId().equals(instanceId))
                .findFirst()
                .orElse(null);
    }

    public CardInstance findCardInPlay(String instanceId) {
        if (activePokemon != null && activePokemon.getInstanceId().equals(instanceId)) {
            return activePokemon;
        }
        return findCardOnBench(instanceId);
    }
}
