package com.team.pokemontcg.engine.trainer;

import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.CardInstance;
import com.team.pokemontcg.engine.model.PlayerState;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Red Card Effect Handler
 * Your opponent shuffles his or her hand into his or her deck and draws 4 cards.
 */
@Component
public class RedCardEffectHandler implements TrainerEffectHandler {

    public static final String STRATEGY_ID = "RED_CARD";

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
        PlayerState opponent = boardState.getOpponentState(playerState.getPlayerId());

        // Opponent shuffles hand into deck
        List<CardInstance> hand = opponent.getHand();
        List<CardInstance> deck = opponent.getDeck();
        deck.addAll(hand);
        hand.clear();
        Collections.shuffle(deck);

        // Opponent draws 4 cards
        opponent.drawMultipleCards(4);

        return playerState;
    }

    @Override
    public String getEffectDescription() {
        return "Your opponent shuffles his or her hand into his or her deck and draws 4 cards.";
    }
}
