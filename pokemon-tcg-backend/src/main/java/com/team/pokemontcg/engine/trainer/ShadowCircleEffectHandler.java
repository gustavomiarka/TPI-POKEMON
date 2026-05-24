package com.team.pokemontcg.engine.trainer;

import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.PlayerState;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Shadow Circle Effect Handler
 * Each Pokémon that has any Darkness Energy attached to it has no Weakness.
 * (This handler just acts as a marker. The logic is applied in DamageCalculator).
 */
@Component
public class ShadowCircleEffectHandler implements TrainerEffectHandler {

    public static final String STRATEGY_ID = "SHADOW_CIRCLE";

    @Override
    public String getStrategyId() {
        return STRATEGY_ID;
    }

    @Override
    public boolean canApply(PlayerState playerState) {
        return true;
    }

    @Override
    public PlayerState apply(BoardState boardState, PlayerState playerState, Optional<String> targetPokemonId) {
        // Automatically handled by GameEngineFacade putting it into boardState.setActiveStadium
        return playerState;
    }

    @Override
    public String getEffectDescription() {
        return "Each Pokémon that has any Darkness Energy attached to it has no Weakness.";
    }
}
