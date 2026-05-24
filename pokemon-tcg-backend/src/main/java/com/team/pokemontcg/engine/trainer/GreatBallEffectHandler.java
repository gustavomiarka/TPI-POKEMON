package com.team.pokemontcg.engine.trainer;

import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.CardInstance;
import com.team.pokemontcg.engine.model.PlayerState;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Great Ball Effect Handler
 * Look at the top 7 cards of your deck. You may reveal a Pokémon you find there and put it into your hand. Shuffle the other cards back into your deck.
 */
@Component
public class GreatBallEffectHandler implements TrainerEffectHandler {

    public static final String STRATEGY_ID = "GREAT_BALL";

    @Override
    public String getStrategyId() {
        return STRATEGY_ID;
    }

    @Override
    public boolean canApply(PlayerState playerState) {
        return !playerState.getDeck().isEmpty();
    }

    @Override
    public PlayerState apply(BoardState boardState, PlayerState playerState, Optional<String> targetPokemonId) {
        List<CardInstance> deck = playerState.getDeck();
        int cardsToLookAt = Math.min(7, deck.size());

        CardInstance foundPokemon = null;
        int foundIndex = -1;

        // Auto-select the first Pokemon found in the top 7 cards
        for (int i = 0; i < cardsToLookAt; i++) {
            CardInstance card = deck.get(i);
            if (card.getTemplate().isPokemon()) {
                foundPokemon = card;
                foundIndex = i;
                break;
            }
        }

        if (foundPokemon != null) {
            deck.remove(foundIndex);
            playerState.getHand().add(foundPokemon);
        }

        Collections.shuffle(deck);

        return playerState;
    }

    @Override
    public String getEffectDescription() {
        return "Look at the top 7 cards of your deck. You may reveal a Pokémon you find there and put it into your hand. Shuffle the other cards back into your deck.";
    }
}
