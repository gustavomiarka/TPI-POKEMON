package com.team.pokemontcg.engine.trainer;

import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.CardInstance;
import com.team.pokemontcg.engine.model.PlayerState;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * TrainerEffectHandler implementation for the "Switch" trainer card.
 * Switch 1 of your Active Pokémon with 1 of your benched Pokémon.
 * When a Pokémon moves to the bench, all Special Conditions are removed.
 */
@Component
public class SwitchEffectHandler implements TrainerEffectHandler {

    public static final String STRATEGY_ID = "SWITCH";

    @Override
    public String getStrategyId() {
        return STRATEGY_ID;
    }

    @Override
    public boolean canApply(PlayerState playerState) {
        return !playerState.getBench().isEmpty() && playerState.getActivePokemon() != null;
    }

    @Override
    public PlayerState apply(BoardState boardState, PlayerState playerState, Optional<String> targetPokemonId) {
        if (targetPokemonId.isEmpty()) {
            throw new IllegalArgumentException("Switch effect requires a target benched Pokémon ID.");
        }

        String targetId = targetPokemonId.get();
        CardInstance targetBench = playerState.findCardOnBench(targetId);
        if (targetBench == null) {
            throw new IllegalArgumentException("Target Pokémon with ID " + targetId + " not found on your bench.");
        }

        CardInstance oldActive = playerState.getActivePokemon();
        if (oldActive != null) {
            oldActive.clearAllStatus();
            playerState.getBench().add(oldActive);
        }

        playerState.getBench().remove(targetBench);
        playerState.setActivePokemon(targetBench);

        return playerState;
    }

    @Override
    public String getEffectDescription() {
        return "Switch your Active Pokémon with 1 of your benched Pokémon.";
    }
}
