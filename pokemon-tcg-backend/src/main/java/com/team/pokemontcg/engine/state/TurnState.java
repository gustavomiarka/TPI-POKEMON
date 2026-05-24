package com.team.pokemontcg.engine.state;

import com.team.pokemontcg.engine.model.BoardState;

public interface TurnState {
    void handleDraw(BoardState board, String playerId);
    void handleEndTurn(BoardState board, String playerId);
}
