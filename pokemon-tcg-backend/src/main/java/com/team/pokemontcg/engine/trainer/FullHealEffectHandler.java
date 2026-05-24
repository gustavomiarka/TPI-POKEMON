package com.team.pokemontcg.engine.trainer;

import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.CardInstance;
import com.team.pokemontcg.engine.model.PlayerState;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * TrainerEffectHandler implementation for the "Full Heal" trainer card.
 * Removes all Special Conditions from your Active Pokémon and heals 60 damage (removes 6 damage counters).
 */
@Component
public class FullHealEffectHandler implements TrainerEffectHandler {

    public static final String STRATEGY_ID = "FULL_HEAL";

    @Override
    public String getStrategyId() {
        return STRATEGY_ID;
    }

    @Override
    public boolean canApply(PlayerState playerState) {
        CardInstance active = playerState.getActivePokemon();
        if (active == null) {
            return false;
        }
        // Playable if there is an active Pokemon that has status effects or damage
        boolean hasStatus = !active.getActiveEffects().isEmpty();
        boolean hasDamage = active.getDamageCounters() > 0;
        return hasStatus || hasDamage;
    }

    @Override
    public PlayerState apply(BoardState boardState, PlayerState playerState, Optional<String> targetPokemonId) {
        CardInstance active = playerState.getActivePokemon();
        if (active == null) {
            throw new IllegalStateException("No active Pokémon to heal.");
        }

        // Clear all status effects
        active.clearAllStatus();

        // Heal 60 damage (removes 6 damage counters)
        active.addDamageCounters(-6);

        return playerState;
    }

    @Override
    public String getEffectDescription() {
        return "Remove all Special Conditions from your Active Pokémon and heal 60 damage from it.";
    }
}
