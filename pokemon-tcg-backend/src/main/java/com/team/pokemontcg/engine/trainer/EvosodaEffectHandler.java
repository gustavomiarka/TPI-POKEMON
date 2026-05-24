package com.team.pokemontcg.engine.trainer;

import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.CardInstance;
import com.team.pokemontcg.engine.model.PlayerState;
import org.springframework.stereotype.Component;

import java.util.Collections;

import java.util.Optional;


/**
 * Evosoda Effect Handler
 * Search your deck for a card that evolves from 1 of your Pokémon and put it onto that Pokémon.
 * (This counts as evolving that Pokémon.) Shuffle your deck afterward.
 */
@Component
public class EvosodaEffectHandler implements TrainerEffectHandler {

    public static final String STRATEGY_ID = "EVOSODA";

    @Override
    public String getStrategyId() {
        return STRATEGY_ID;
    }

    @Override
    public boolean canApply(PlayerState playerState) {
        // Can apply if player has a Pokemon that can evolve, and the evolution is in the deck.
        // We will do a generic check: does the deck contain ANY evolution card?
        return playerState.getDeck().stream()
                .anyMatch(c -> c.getTemplate().subtypes() != null && c.getTemplate().subtypes().stream().anyMatch(st -> st.startsWith("Evolves from ")));
    }

    @Override
    public PlayerState apply(BoardState boardState, PlayerState playerState, Optional<String> targetPokemonId) {
        if (targetPokemonId.isEmpty()) {
            throw new IllegalArgumentException("Evosoda requires a target Pokémon ID.");
        }

        String targetId = targetPokemonId.get();
        CardInstance target = playerState.findCardInPlay(targetId);
        if (target == null) {
            throw new IllegalArgumentException("Target Pokémon with ID " + targetId + " not found in play.");
        }

        String targetName = target.getTemplate().name();

        // Search deck for an evolution of this target
        Optional<CardInstance> evolutionOpt = playerState.getDeck().stream()
                .filter(c -> c.getTemplate().subtypes() != null && c.getTemplate().subtypes().contains("Evolves from " + targetName))
                .findFirst();

        if (evolutionOpt.isPresent()) {
            CardInstance evolution = evolutionOpt.get();
            playerState.getDeck().remove(evolution);

            // Evolve the target
            evolution.setEvolvedFrom(target);
            evolution.setDamageCounters(target.getDamageCounters());
            evolution.getAttachedEnergies().addAll(target.getAttachedEnergies());
            evolution.setAttachedTool(target.getAttachedTool());
            evolution.setEnteredPlayTurn(boardState.getTurnNumber());
            evolution.clearAllStatus();

            if (playerState.getActivePokemon() == target) {
                playerState.setActivePokemon(evolution);
            } else {
                int index = playerState.getBench().indexOf(target);
                if (index != -1) {
                    playerState.getBench().set(index, evolution);
                }
            }
        }

        // Always shuffle
        Collections.shuffle(playerState.getDeck());

        return playerState;
    }

    @Override
    public String getEffectDescription() {
        return "Search your deck for a card that evolves from 1 of your Pokémon and put it onto that Pokémon.";
    }
}
