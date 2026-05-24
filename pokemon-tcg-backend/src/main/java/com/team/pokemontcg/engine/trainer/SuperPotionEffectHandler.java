package com.team.pokemontcg.engine.trainer;

import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.CardInstance;
import com.team.pokemontcg.engine.model.PlayerState;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Super Potion Effect Handler
 * Heal 60 damage from 1 of your Pokémon. If you do, discard an Energy attached to that Pokémon.
 */
@Component
public class SuperPotionEffectHandler implements TrainerEffectHandler {

    public static final String STRATEGY_ID = "SUPER_POTION";

    @Override
    public String getStrategyId() {
        return STRATEGY_ID;
    }

    @Override
    public boolean canApply(PlayerState playerState) {
        CardInstance active = playerState.getActivePokemon();
        boolean activeValid = (active != null && active.getDamageCounters() > 0 && !active.getAttachedEnergies().isEmpty());
        boolean benchValid = playerState.getBench().stream().anyMatch(p -> p.getDamageCounters() > 0 && !p.getAttachedEnergies().isEmpty());
        return activeValid || benchValid;
    }

    @Override
    public PlayerState apply(BoardState boardState, PlayerState playerState, Optional<String> targetPokemonId) {
        if (targetPokemonId.isEmpty()) {
            throw new IllegalArgumentException("Super Potion requires a target Pokémon ID.");
        }

        String targetId = targetPokemonId.get();
        CardInstance target = playerState.findCardInPlay(targetId);
        if (target == null) {
            throw new IllegalArgumentException("Target Pokémon with ID " + targetId + " not found in play.");
        }

        if (target.getDamageCounters() <= 0) {
            throw new IllegalArgumentException("Target Pokémon is not damaged.");
        }
        if (target.getAttachedEnergies().isEmpty()) {
            throw new IllegalArgumentException("Target Pokémon has no Energy to discard.");
        }

        // Heal 60 (6 counters)
        target.addDamageCounters(-6);

        // Discard 1 Energy
        CardInstance energy = target.getAttachedEnergies().remove(0);
        playerState.getDiscardPile().add(energy);

        return playerState;
    }

    @Override
    public String getEffectDescription() {
        return "Heal 60 damage from 1 of your Pokémon. If you do, discard an Energy attached to that Pokémon.";
    }
}
