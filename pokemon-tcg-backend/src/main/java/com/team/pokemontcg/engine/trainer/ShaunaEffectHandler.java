package com.team.pokemontcg.engine.trainer;

import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.CardInstance;
import com.team.pokemontcg.engine.model.PlayerState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Component
public class ShaunaEffectHandler implements TrainerEffectHandler {

    public static final String STRATEGY_ID = "SHAUNA";

    @Override
    public String getStrategyId() {
        return STRATEGY_ID;
    }

    @Override
    public boolean canApply(PlayerState playerState) {
        return !playerState.getDeck().isEmpty() || !playerState.getHand().isEmpty();
    }

    @Override
    public PlayerState apply(BoardState boardState, PlayerState playerState, Optional<String> targetPokemonId) {
        List<CardInstance> handCards = new ArrayList<>(playerState.getHand());
        playerState.getHand().clear();

        for (CardInstance card : handCards) {
            playerState.getDeck().add(card);
        }

        Collections.shuffle(playerState.getDeck());
        boardState.addLog(playerState.getUsername() + " shuffled their hand into their deck.");

        playerState.drawMultipleCards(5);
        boardState.addLog(playerState.getUsername() + " drew 5 cards.");

        return playerState;
    }

    @Override
    public String getEffectDescription() {
        return "Shuffle your hand into your deck. Then, draw 5 cards.";
    }
}
