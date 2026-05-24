package com.team.pokemontcg.engine.trainer;

import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.CardInstance;
import com.team.pokemontcg.engine.model.PlayerState;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Optional;

/**
 * Cassius Effect Handler
 * Shuffle 1 of your Pokémon in play and all cards attached to it into your deck.
 */
@Component
public class CassiusEffectHandler implements TrainerEffectHandler {

    public static final String STRATEGY_ID = "CASSIUS";

    @Override
    public String getStrategyId() {
        return STRATEGY_ID;
    }

    @Override
    public boolean canApply(PlayerState playerState) {
        // Can apply if the player has any Pokemon in play (which they always do if the game is active)
        return playerState.getActivePokemon() != null || !playerState.getBench().isEmpty();
    }

    @Override
    public PlayerState apply(BoardState boardState, PlayerState playerState, Optional<String> targetPokemonId) {
        if (targetPokemonId.isEmpty()) {
            throw new IllegalArgumentException("Cassius requires a target Pokémon ID.");
        }

        String targetId = targetPokemonId.get();
        CardInstance target = playerState.findCardInPlay(targetId);
        if (target == null) {
            throw new IllegalArgumentException("Target Pokémon with ID " + targetId + " not found in play.");
        }

        // Add Pokemon and all attached cards (Energies, Tool, underlying evolutions) to deck
        playerState.getDeck().add(target);
        playerState.getDeck().addAll(target.getAttachedEnergies());
        
        if (target.getAttachedTool() != null) {
            playerState.getDeck().add(target.getAttachedTool());
        }

        // Remove from board
        if (playerState.getActivePokemon() == target) {
            playerState.setActivePokemon(null); // Will force a promotion in the game engine
        } else {
            playerState.getBench().remove(target);
        }

        // Clean up the instance state
        target.getAttachedEnergies().clear();
        target.setAttachedTool(null);
        target.setDamageCounters(0);
        target.clearAllStatus();

        // Shuffle deck
        Collections.shuffle(playerState.getDeck());

        return playerState;
    }

    @Override
    public String getEffectDescription() {
        return "Shuffle 1 of your Pokémon in play and all cards attached to it into your deck.";
    }
}
