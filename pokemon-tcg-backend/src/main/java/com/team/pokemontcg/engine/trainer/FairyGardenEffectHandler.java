package com.team.pokemontcg.engine.trainer;

import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.PlayerState;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Fairy Garden Effect Handler
 * Each Pokémon that has any Fairy Energy attached to it (both yours and your opponent's) has no Retreat Cost.
 */
@Component
public class FairyGardenEffectHandler implements TrainerEffectHandler {

    public static final String STRATEGY_ID = "FAIRY_GARDEN";

    @Override
    public String getStrategyId() {
        return STRATEGY_ID;
    }

    @Override
    public boolean canApply(PlayerState playerState) {
        return true; // Stadiums can usually always be played unless they are already in play
    }

    @Override
    public PlayerState apply(BoardState boardState, PlayerState playerState, Optional<String> targetPokemonId) {
        // The effect is passive and evaluated in DamageCalculator and RuleValidator
        return playerState;
    }

    @Override
    public String getEffectDescription() {
        return "Each Pokémon that has any Fairy Energy attached to it (both yours and your opponent's) has no Retreat Cost.";
    }
}
