package com.team.pokemontcg.engine;

import com.team.pokemontcg.engine.exception.InvalidMoveException;
import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.CardInstance;
import com.team.pokemontcg.engine.model.PlayerState;
import com.team.pokemontcg.engine.model.TurnPhase;

public class TurnManager {

    private final StatusEffectManager statusEffectManager;
    private final VictoryConditionChecker victoryChecker;

    public TurnManager(StatusEffectManager statusEffectManager, VictoryConditionChecker victoryChecker) {
        this.statusEffectManager = statusEffectManager;
        this.victoryChecker = victoryChecker;
    }

    public void startTurn(BoardState board, String playerId) {
        if (!board.getCurrentTurnOwnerId().equals(playerId)) {
            throw new InvalidMoveException("No es tu turno para empezar");
        }
        
        PlayerState activePlayer = board.getPlayerState(playerId);
        activePlayer.resetTurnFlags();

        board.addLog("----------------------------------------");
        board.addLog("Comienza el Turno " + board.getTurnNumber() + " de " + activePlayer.getUsername() + ".");

        // 1. Draw Phase
        board.setPhase(TurnPhase.DRAW);
        executeDrawPhase(board, activePlayer);
    }

    private void executeDrawPhase(BoardState board, PlayerState player) {
        // First player does not draw on their very first turn (Turn 1, Player 1)
        if (board.getTurnNumber() == 1 && board.getPlayer1() == player) {
            board.addLog(player.getUsername() + " no roba carta al inicio de su primer turno (Regla de Turno 1).");
            board.setPhase(TurnPhase.MAIN);
            return;
        }

        // Draw mandatory card
        CardInstance card = player.drawCard();
        if (card == null) {
            board.addLog("¡" + player.getUsername() + " no puede robar una carta al comenzar su turno porque su mazo está vacío!");
            // Defeat by empty deck
            victoryChecker.declareLossByEmptyDeck(board, player.getPlayerId());
            return;
        }

        board.addLog(player.getUsername() + " robó su carta obligatoria al inicio del turno.");

        // Transition to Main Phase automatically after draw
        board.setPhase(TurnPhase.MAIN);
    }

    public void endTurn(BoardState board, String playerId) {
        if (!board.getCurrentTurnOwnerId().equals(playerId)) {
            throw new InvalidMoveException("Solo el jugador activo puede terminar el turno");
        }

        PlayerState activePlayer = board.getPlayerState(playerId);
        board.addLog(activePlayer.getUsername() + " terminó su turno.");

        // Transition to Between Turns
        board.setPhase(TurnPhase.BETWEEN_TURNS);
        executeBetweenTurnsPhase(board);

        if (board.getWinnerId() != null) {
            return; // Game has finished
        }

        // Increment Turn and Swap player
        board.incrementTurnNumber();
        String nextPlayerId = board.getOpponentState(playerId).getPlayerId();
        board.setCurrentTurnOwnerId(nextPlayerId);

        // Start next turn
        startTurn(board, nextPlayerId);
    }

    private void executeBetweenTurnsPhase(BoardState board) {
        board.addLog("--- Fase de Entre Turnos ---");
        // Apply status effects to active Pokémon between turns
        PlayerState p1 = board.getPlayer1();
        PlayerState p2 = board.getPlayer2();

        if (p1.getActivePokemon() != null) {
            statusEffectManager.processBetweenTurns(p1.getActivePokemon(), board, p1.getUsername());
        }
        if (p2.getActivePokemon() != null) {
            statusEffectManager.processBetweenTurns(p2.getActivePokemon(), board, p2.getUsername());
        }

        // Verify knockouts and victory conditions
        victoryChecker.checkBoardKnockouts(board);
    }
}
