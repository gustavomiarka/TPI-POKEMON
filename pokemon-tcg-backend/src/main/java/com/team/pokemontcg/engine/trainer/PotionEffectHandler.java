package com.team.pokemontcg.engine.trainer;

import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.CardInstance;
import com.team.pokemontcg.engine.model.PlayerState;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * TrainerEffectHandler implementation for the "Potion" trainer card.
 * Restores 30 HP to one of your Pokémon.
 */
@Component
public class PotionEffectHandler implements TrainerEffectHandler {

    public static final String STRATEGY_ID = "POTION";

    @Override
    public String getStrategyId() {
        return STRATEGY_ID;
    }

    @Override
    public boolean canApply(PlayerState playerState) {
        CardInstance active = playerState.getActivePokemon();
        boolean activeDamaged = (active != null && active.getDamageCounters() > 0);
        boolean benchDamaged = playerState.getBench().stream().anyMatch(p -> p.getDamageCounters() > 0);
        return activeDamaged || benchDamaged;
    }

    @Override
    public PlayerState apply(BoardState boardState, PlayerState playerState, Optional<String> targetPokemonId) {
        if (targetPokemonId.isEmpty()) {
            throw new IllegalArgumentException("Potion effect requires a target Pokémon ID.");
        }

        String targetId = targetPokemonId.get();
        CardInstance target = playerState.findCardInPlay(targetId);
        if (target == null) {
            throw new IllegalArgumentException("Target Pokémon with ID " + targetId + " not found in play.");
        }

        target.addDamageCounters(-3);
        return playerState;
    }

    @Override
    public String getEffectDescription() {
        return "Heal 30 damage from 1 of your Pokémon.";
    }
}
