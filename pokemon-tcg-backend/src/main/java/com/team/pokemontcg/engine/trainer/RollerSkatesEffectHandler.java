package com.team.pokemontcg.engine.trainer;

import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.PlayerState;
import com.team.pokemontcg.engine.CoinService;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Roller Skates Effect Handler
 * Flip a coin. If heads, draw 3 cards.
 */
@Component
public class RollerSkatesEffectHandler implements TrainerEffectHandler {

    public static final String STRATEGY_ID = "ROLLER_SKATES";
    private final CoinService coinService;

    public RollerSkatesEffectHandler(CoinService coinService) {
        this.coinService = coinService;
    }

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
        boolean heads = coinService.flip();
        com.team.pokemontcg.dto.CoinFlipResult flipResult = new com.team.pokemontcg.dto.CoinFlipResult(
            playerState.getPlayerId(),
            "TRAINER_EFFECT",
            heads,
            System.currentTimeMillis()
        );
        boardState.setLastCoinFlip(flipResult);

        if (heads) {
            playerState.drawMultipleCards(3);
            boardState.addLog(playerState.getUsername() + " flipped heads and drew 3 cards.");
        } else {
            boardState.addLog(playerState.getUsername() + " flipped tails.");
        }
        return playerState;
    }

    @Override
    public String getEffectDescription() {
        return "Flip a coin. If heads, draw 3 cards.";
    }
}
