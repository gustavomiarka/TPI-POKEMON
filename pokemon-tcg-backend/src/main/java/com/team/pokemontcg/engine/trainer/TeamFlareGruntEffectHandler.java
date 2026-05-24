package com.team.pokemontcg.engine.trainer;

import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.CardInstance;
import com.team.pokemontcg.engine.model.PlayerState;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class TeamFlareGruntEffectHandler implements TrainerEffectHandler {

    public static final String STRATEGY_ID = "TEAM_FLARE_GRUNT";

    @Override
    public String getStrategyId() {
        return STRATEGY_ID;
    }

    @Override
    public boolean canApply(PlayerState player) {
        return true;
    }

    @Override
    public PlayerState apply(BoardState board, PlayerState player, Optional<String> targetPokemonId) {
        if (targetPokemonId.isEmpty()) {
            throw new IllegalArgumentException("Team Flare Grunt requires a target opponent Pokémon ID.");
        }

        String targetPokemonInstanceId = targetPokemonId.get();
        PlayerState opponent = board.getOpponentState(player.getPlayerId());

        CardInstance target = null;
        if (opponent.getActivePokemon() != null && opponent.getActivePokemon().getInstanceId().equals(targetPokemonInstanceId)) {
            target = opponent.getActivePokemon();
        } else {
            target = opponent.getBench().stream()
                    .filter(c -> c.getInstanceId().equals(targetPokemonInstanceId))
                    .findFirst()
                    .orElse(null);
        }

        if (target == null) {
            throw new IllegalArgumentException("Target Pokémon not found on opponent's board.");
        }

        if (target.getAttachedEnergies().isEmpty()) {
            throw new IllegalStateException("Target Pokémon has no attached energy to discard.");
        }

        // Discard 1 Energy
        CardInstance energyToDiscard = target.getAttachedEnergies().remove(0);
        opponent.getDiscardPile().add(energyToDiscard);

        board.addLog(player.getUsername() + " played Team Flare Grunt and discarded " + energyToDiscard.getTemplate().name() + " from " + target.getTemplate().name() + ".");
        return player;
    }

    @Override
    public String getEffectDescription() {
        return "Discard an Energy attached to 1 of your opponent's Pokémon.";
    }
}
