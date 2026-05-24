package com.team.pokemontcg.engine.trainer;

import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.CardInstance;
import com.team.pokemontcg.engine.model.PlayerState;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * TrainerEffectHandler implementation for the "Muscle Band" Pokémon Tool card.
 * The attacks of the Pokémon this card is attached to do 20 more damage to the opponent's Active Pokémon.
 */
@Component
public class MuscleBandEffectHandler implements TrainerEffectHandler {

    public static final String STRATEGY_ID = "MUSCLE_BAND";

    @Override
    public String getStrategyId() {
        return STRATEGY_ID;
    }

    @Override
    public boolean canApply(PlayerState playerState) {
        // Can be played if the player has an active Pokemon to attach to (or a targeted Pokemon)
        return playerState.getActivePokemon() != null;
    }

    @Override
    public PlayerState apply(BoardState boardState, PlayerState playerState, Optional<String> targetPokemonId) {
        if (targetPokemonId.isEmpty()) {
            throw new IllegalArgumentException("Muscle Band requires a target Pokémon ID to attach to.");
        }

        String targetId = targetPokemonId.get();
        CardInstance target = playerState.findCardInPlay(targetId);
        if (target == null) {
            throw new IllegalArgumentException("Target Pokémon with ID " + targetId + " not found in play.");
        }

        if (target.getAttachedTool() != null) {
            throw new IllegalStateException("Pokémon already has a Tool attached.");
        }

        // The GameEngineFacade places the card in the discard pile right before calling apply().
        // We need to retrieve it from the discard pile to attach it to the Pokemon.
        List<CardInstance> discardPile = playerState.getDiscardPile();
        if (discardPile.isEmpty()) {
            throw new IllegalStateException("Cannot find Muscle Band card to attach.");
        }
        
        CardInstance muscleBandCard = discardPile.remove(discardPile.size() - 1);
        
        if (!"MUSCLE_BAND".equals(muscleBandCard.getTemplate().trainerEffectStrategyId())) {
            // Put it back if it's somehow not the muscle band (shouldn't happen in the current flow)
            discardPile.add(muscleBandCard);
            throw new IllegalStateException("The last discarded card is not Muscle Band.");
        }

        target.setAttachedTool(muscleBandCard);
        
        return playerState;
    }

    @Override
    public String getEffectDescription() {
        return "Attach to a Pokémon. The attacks of this Pokémon do 20 more damage to your opponent's Active Pokémon.";
    }
}
