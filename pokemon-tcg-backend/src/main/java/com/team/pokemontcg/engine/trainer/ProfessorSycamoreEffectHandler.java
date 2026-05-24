package com.team.pokemontcg.engine.trainer;

import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.PlayerState;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Professor Sycamore Effect Handler
 * Discard your hand and draw 7 cards.
 */
@Component
public class ProfessorSycamoreEffectHandler implements TrainerEffectHandler {

    public static final String STRATEGY_ID = "PROFESSOR_SYCAMORE";

    @Override
    public String getStrategyId() {
        return STRATEGY_ID;
    }

    @Override
    public boolean canApply(PlayerState playerState) {
        // Can always apply, even if deck is empty (you will just lose if you draw from an empty deck)
        // However, normally if you have no deck you can't play it, but we let standard rules handle deck out on draw
        return !playerState.getDeck().isEmpty() || !playerState.getHand().isEmpty();
    }

    @Override
    public PlayerState apply(BoardState boardState, PlayerState playerState, Optional<String> targetPokemonId) {
        // 1. Discard hand
        playerState.getDiscardPile().addAll(playerState.getHand());
        playerState.getHand().clear();

        // 2. Draw 7 cards
        playerState.drawMultipleCards(7);

        return playerState;
    }

    @Override
    public String getEffectDescription() {
        return "Discard your hand and draw 7 cards.";
    }
}
