package com.team.pokemontcg.engine.trainer;

import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.CardInstance;
import com.team.pokemontcg.engine.model.PlayerState;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Max Revive Effect Handler
 * Put a Pokémon from your discard pile on top of your deck.
 */
@Component
public class MaxReviveEffectHandler implements TrainerEffectHandler {

    public static final String STRATEGY_ID = "MAX_REVIVE";

    @Override
    public String getStrategyId() {
        return STRATEGY_ID;
    }

    @Override
    public boolean canApply(PlayerState playerState) {
        return playerState.getDiscardPile().stream().anyMatch(c -> c.getTemplate().isPokemon());
    }

    @Override
    public PlayerState apply(BoardState boardState, PlayerState playerState, Optional<String> targetPokemonId) {
        List<CardInstance> discard = playerState.getDiscardPile();
        
        CardInstance foundPokemon = null;
        for (int i = 0; i < discard.size(); i++) {
            CardInstance card = discard.get(i);
            // Since we don't have interactive select from discard pile yet, auto-select the first Pokemon
            if (card.getTemplate().isPokemon()) {
                foundPokemon = card;
                discard.remove(i);
                break;
            }
        }

        if (foundPokemon != null) {
            // Restore its damage and status to original state
            foundPokemon.setDamageCounters(0);
            foundPokemon.clearAllStatus();
            foundPokemon.getAttachedEnergies().clear();
            foundPokemon.setAttachedTool(null);
            
            // Put on top of deck (index 0)
            playerState.getDeck().add(0, foundPokemon);
        }

        return playerState;
    }

    @Override
    public String getEffectDescription() {
        return "Put a Pokémon from your discard pile on top of your deck.";
    }
}
