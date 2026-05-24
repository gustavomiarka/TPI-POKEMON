package com.team.pokemontcg.dto;

import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.PlayerState;

import java.util.List;
import java.util.stream.Collectors;

public record GameStateSnapshot(
    String gameId,
    String status,
    String phase,
    int turnNumber,
    String currentTurnOwnerId,
    String winnerId,
    CardInstanceDto activeStadium,
    List<String> logs,
    PlayerSnapshot myState,
    OpponentSnapshot opponentState,
    CoinFlipResult lastCoinFlip
) {

    public static GameStateSnapshot create(BoardState board, String viewerPlayerId) {
        PlayerState me = board.getPlayerState(viewerPlayerId);
        PlayerState opponent = board.getOpponentState(viewerPlayerId);

        if (me == null || opponent == null) {
            throw new IllegalArgumentException("El espectador / jugador no forma parte de esta partida");
        }

        PlayerSnapshot myState = PlayerSnapshot.from(me);
        OpponentSnapshot opponentState = OpponentSnapshot.from(opponent);

        return new GameStateSnapshot(
            board.getGameId(),
            board.getStatus().name(),
            board.getPhase().name(),
            board.getTurnNumber(),
            board.getCurrentTurnOwnerId(),
            board.getWinnerId(),
            CardInstanceDto.from(board.getActiveStadium()),
            board.getLogs(),
            myState,
            opponentState,
            board.getLastCoinFlip()
        );
    }


    public record PlayerSnapshot(
        String playerId,
        String username,
        List<CardInstanceDto> hand,
        CardInstanceDto activePokemon,
        List<CardInstanceDto> bench,
        int deckSize,
        int prizeCardsCount,
        List<CardInstanceDto> discardPile,
        int mulliganCount,
        boolean attachedEnergyThisTurn,
        boolean playedSupporterThisTurn,
        boolean playedStadiumThisTurn,
        boolean retreatedThisTurn
    ) {
        public static PlayerSnapshot from(PlayerState state) {
            List<CardInstanceDto> hand = state.getHand().stream()
                    .map(CardInstanceDto::from)
                    .collect(Collectors.toList());

            CardInstanceDto activePokemon = CardInstanceDto.from(state.getActivePokemon());

            List<CardInstanceDto> bench = state.getBench().stream()
                    .map(CardInstanceDto::from)
                    .collect(Collectors.toList());

            List<CardInstanceDto> discardPile = state.getDiscardPile().stream()
                    .map(CardInstanceDto::from)
                    .collect(Collectors.toList());

            return new PlayerSnapshot(
                state.getPlayerId(),
                state.getUsername(),
                hand,
                activePokemon,
                bench,
                state.getDeck().size(),
                state.getPrizeCards().size(),
                discardPile,
                state.getMulliganCount(),
                state.hasAttachedEnergyThisTurn(),
                state.hasPlayedSupporterThisTurn(),
                state.hasPlayedStadiumThisTurn(),
                state.hasRetreatedThisTurn()
            );
        }
    }

    public record OpponentSnapshot(
        String playerId,
        String username,
        int handSize, // Hides exact card details!
        CardInstanceDto activePokemon,
        List<CardInstanceDto> bench,
        int deckSize,
        int prizeCardsCount,
        List<CardInstanceDto> discardPile,
        int mulliganCount
    ) {
        public static OpponentSnapshot from(PlayerState state) {
            CardInstanceDto activePokemon = CardInstanceDto.from(state.getActivePokemon());

            List<CardInstanceDto> bench = state.getBench().stream()
                    .map(CardInstanceDto::from)
                    .collect(Collectors.toList());

            List<CardInstanceDto> discardPile = state.getDiscardPile().stream()
                    .map(CardInstanceDto::from)
                    .collect(Collectors.toList());

            return new OpponentSnapshot(
                state.getPlayerId(),
                state.getUsername(),
                state.getHand().size(),
                activePokemon,
                bench,
                state.getDeck().size(),
                state.getPrizeCards().size(),
                discardPile,
                state.getMulliganCount()
            );
        }
    }
}
