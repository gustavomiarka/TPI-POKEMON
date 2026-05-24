package com.team.pokemontcg.engine.trainer;

import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.CardInstance;
import com.team.pokemontcg.engine.model.PlayerState;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * TrainerEffectHandler implementation for the "Hard Charm" Pokémon Tool card.
 * Any damage done to the Pokémon this card is attached to by an opponent's attack is reduced by 20.
 */
@Component
public class HardCharmEffectHandler implements TrainerEffectHandler {

    public static final String STRATEGY_ID = "HARD_CHARM";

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
            throw new IllegalArgumentException("Hard Charm requires a target Pokémon ID to attach to.");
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
            throw new IllegalStateException("Cannot find Hard Charm card to attach.");
        }
        
        CardInstance hardCharmCard = discardPile.remove(discardPile.size() - 1);
        
        if (!"HARD_CHARM".equals(hardCharmCard.getTemplate().trainerEffectStrategyId())) {
            // Put it back if it's somehow not the hard charm (shouldn't happen in the current flow)
            discardPile.add(hardCharmCard);
            throw new IllegalStateException("The last discarded card is not Hard Charm.");
        }

        target.setAttachedTool(hardCharmCard);
        
        return playerState;
    }

    @Override
    public String getEffectDescription() {
        return "Attach to a Pokémon. Any damage done to this Pokémon by an opponent's attack is reduced by 20.";
    }
}
