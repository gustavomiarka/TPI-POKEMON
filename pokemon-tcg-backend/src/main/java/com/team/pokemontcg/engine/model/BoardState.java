package com.team.pokemontcg.engine.model;

import com.team.pokemontcg.dto.CoinFlipResult;

public class BoardState {
    private final String gameId;
    private final PlayerState player1;
    private final PlayerState player2;
    private CardInstance activeStadium = null;
    private String currentTurnOwnerId;
    private int turnNumber = 1;
    private TurnPhase phase = TurnPhase.SETUP;
    private GameStatus status = GameStatus.WAITING;
    private String winnerId = null;
    private final java.util.List<String> logs = new java.util.ArrayList<>();
    private CoinFlipResult lastCoinFlip = null;


    public BoardState(String gameId, PlayerState player1, PlayerState player2) {
        this.gameId = gameId;
        this.player1 = player1;
        this.player2 = player2;
        this.currentTurnOwnerId = player1.getPlayerId(); // default to p1 starting
    }

    public java.util.List<String> getLogs() {
        return logs;
    }

    public void addLog(String log) {
        this.logs.add(log);
    }

    public String getGameId() {
        return gameId;
    }

    public PlayerState getPlayer1() {
        return player1;
    }

    public PlayerState getPlayer2() {
        return player2;
    }

    public CardInstance getActiveStadium() {
        return activeStadium;
    }

    public void setActiveStadium(CardInstance activeStadium) {
        this.activeStadium = activeStadium;
    }

    public String getCurrentTurnOwnerId() {
        return currentTurnOwnerId;
    }

    public void setCurrentTurnOwnerId(String currentTurnOwnerId) {
        this.currentTurnOwnerId = currentTurnOwnerId;
    }

    public int getTurnNumber() {
        return turnNumber;
    }

    public void incrementTurnNumber() {
        this.turnNumber++;
    }

    public void setTurnNumber(int turnNumber) {
        this.turnNumber = turnNumber;
    }

    public TurnPhase getPhase() {
        return phase;
    }

    public void setPhase(TurnPhase phase) {
        this.phase = phase;
    }

    public GameStatus getStatus() {
        return status;
    }

    public void setStatus(GameStatus status) {
        this.status = status;
    }

    public String getWinnerId() {
        return winnerId;
    }

    public void setWinnerId(String winnerId) {
        this.winnerId = winnerId;
        if (winnerId != null) {
            this.status = GameStatus.FINISHED;
        }
    }

    // Helper methods
    public PlayerState getPlayerState(String playerId) {
        if (player1.getPlayerId().equals(playerId)) {
            return player1;
        } else if (player2.getPlayerId().equals(playerId)) {
            return player2;
        }
        return null;
    }

    public PlayerState getOpponentState(String playerId) {
        if (player1.getPlayerId().equals(playerId)) {
            return player2;
        } else if (player2.getPlayerId().equals(playerId)) {
            return player1;
        }
        return null;
    }

    public PlayerState getActivePlayer() {
        return getPlayerState(currentTurnOwnerId);
    }

    public PlayerState getOpponentPlayer() {
        return getOpponentState(currentTurnOwnerId);
    }

    public CoinFlipResult getLastCoinFlip() {
        return lastCoinFlip;
    }

    public void setLastCoinFlip(CoinFlipResult lastCoinFlip) {
        this.lastCoinFlip = lastCoinFlip;
    }
}

