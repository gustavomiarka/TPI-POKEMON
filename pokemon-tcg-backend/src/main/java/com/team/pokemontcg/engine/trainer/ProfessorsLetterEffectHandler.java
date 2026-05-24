package com.team.pokemontcg.engine.trainer;

import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.CardInstance;
import com.team.pokemontcg.engine.model.PlayerState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * TrainerEffectHandler implementation for the "Professor's Letter" trainer card.
 * Search your deck for up to 2 basic Energy cards, reveal them, and put them into your hand.
 * Then, shuffle your deck.
 */
@Component
public class ProfessorsLetterEffectHandler implements TrainerEffectHandler {

    public static final String STRATEGY_ID = "PROFESSOR_LETTER";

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
        List<CardInstance> hand = playerState.getHand();

        List<CardInstance> foundEnergy = new ArrayList<>();
        for (CardInstance card : deck) {
            if (card.getTemplate().isBasicEnergy()) {
                foundEnergy.add(card);
                if (foundEnergy.size() == 2) {
                    break;
                }
            }
        }

        // Add found energy cards to hand and remove them from deck
        for (CardInstance energy : foundEnergy) {
            deck.remove(energy);
            hand.add(energy);
        }

        // Shuffle deck
        Collections.shuffle(deck);

        return playerState;
    }

    @Override
    public String getEffectDescription() {
        return "Search your deck for up to 2 basic Energy cards, put them in your hand, and shuffle your deck.";
    }
}
