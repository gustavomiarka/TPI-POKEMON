package com.team.pokemontcg.engine.trainer;

import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.PlayerState;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * TrainerEffectHandler implementation for the "Tierno" trainer card.
 * Draw 3 cards.
 */
@Component
public class TiernoEffectHandler implements TrainerEffectHandler {

    public static final String STRATEGY_ID = "TIERNO";

    @Override
    public String getStrategyId() {
        return STRATEGY_ID;
    }

    @Override
    public boolean canApply(PlayerState playerState) {
        return !playerState.getDeck().isEmpty();
    }

    @Override
    public PlayerState apply(BoardState boardState, PlayerState playerState, Optional<String> targetPokemonId) {
        if (playerState.getDeck().isEmpty()) {
            throw new IllegalStateException("Cannot play Tierno with an empty deck.");
        }

        playerState.drawMultipleCards(3);

        return playerState;
    }

    @Override
    public String getEffectDescription() {
        return "Draw 3 cards.";
    }
}
