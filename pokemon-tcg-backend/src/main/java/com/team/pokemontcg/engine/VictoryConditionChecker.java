package com.team.pokemontcg.engine;

import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.CardInstance;
import com.team.pokemontcg.engine.model.PlayerState;

public class VictoryConditionChecker {

    public void declareLossByEmptyDeck(BoardState board, String defeatedPlayerId) {
        PlayerState defeated = board.getPlayerState(defeatedPlayerId);
        PlayerState opponent = board.getOpponentState(defeatedPlayerId);
        board.setWinnerId(opponent.getPlayerId());
        board.addLog("¡" + defeated.getUsername() + " se ha quedado sin cartas en su mazo!");
        board.addLog("¡" + opponent.getUsername() + " gana la partida!");
    }

    public void checkBoardKnockouts(BoardState board) {
        PlayerState p1 = board.getPlayer1();
        PlayerState p2 = board.getPlayer2();

        boolean p1KnockedOut = p1.getActivePokemon() != null && p1.getActivePokemon().isKnockedOut();
        boolean p2KnockedOut = p2.getActivePokemon() != null && p2.getActivePokemon().isKnockedOut();

        if (p1KnockedOut && p2KnockedOut) {
            // Mutual KO check
            handleMutualKnockout(board);
            return;
        }

        if (p1KnockedOut) {
            handleSingleKnockout(board, p1, p2);
        }

        if (p2KnockedOut) {
            handleSingleKnockout(board, p2, p1);
        }

        // Verify Prize counts for victory
        if (p1.getPrizeCards().isEmpty() && board.getWinnerId() == null) {
            board.setWinnerId(p1.getPlayerId());
            board.addLog("¡" + p1.getUsername() + " ha tomado todas sus cartas de Premio!");
            board.addLog("¡" + p1.getUsername() + " gana la partida!");
        } else if (p2.getPrizeCards().isEmpty() && board.getWinnerId() == null) {
            board.setWinnerId(p2.getPlayerId());
            board.addLog("¡" + p2.getUsername() + " ha tomado todas sus cartas de Premio!");
            board.addLog("¡" + p2.getUsername() + " gana la partida!");
        }
    }

    private void handleSingleKnockout(BoardState board, PlayerState defeated, PlayerState victor) {
        CardInstance active = defeated.getActivePokemon();
        defeated.getDiscardPile().add(active);
        defeated.getDiscardPile().addAll(active.getAttachedEnergies());
        if (active.getAttachedTool() != null) {
            defeated.getDiscardPile().add(active.getAttachedTool());
        }
        defeated.setActivePokemon(null);

        board.addLog("¡" + active.getTemplate().name() + " de " + defeated.getUsername() + " fue Fuera de Combate (Knocked Out)!");

        // Draw Prize cards: 1 card, or 2 if the defeated card is an EX or Mega Pokémon
        int prizesToTake = (active.getTemplate().isEx() || active.getTemplate().isMega()) ? 2 : 1;
        prizesToTake = Math.min(prizesToTake, victor.getPrizeCards().size());
        for (int i = 0; i < prizesToTake; i++) {
            if (!victor.getPrizeCards().isEmpty()) {
                CardInstance prize = victor.getPrizeCards().remove(0);
                victor.getHand().add(prize);
            }
        }
        board.addLog(victor.getUsername() + " tomó " + prizesToTake + " carta(s) de Premio.");

        // Check if defeated player has Bench Pokémon to replace Active
        if (defeated.getBench().isEmpty()) {
            // Victor wins immediately by total knockout
            board.setWinnerId(victor.getPlayerId());
            board.addLog("¡" + defeated.getUsername() + " no tiene más Pokémon en su Banca para reemplazar a su Pokémon Activo!");
            board.addLog("¡" + victor.getUsername() + " gana la partida!");
        }
    }

    private void handleMutualKnockout(BoardState board) {
        PlayerState p1 = board.getPlayer1();
        PlayerState p2 = board.getPlayer2();

        CardInstance active1 = p1.getActivePokemon();
        CardInstance active2 = p2.getActivePokemon();

        // Discard p1
        p1.getDiscardPile().add(active1);
        p1.getDiscardPile().addAll(active1.getAttachedEnergies());
        if (active1.getAttachedTool() != null) {
            p1.getDiscardPile().add(active1.getAttachedTool());
        }
        p1.setActivePokemon(null);

        // Discard p2
        p2.getDiscardPile().add(active2);
        p2.getDiscardPile().addAll(active2.getAttachedEnergies());
        if (active2.getAttachedTool() != null) {
            p2.getDiscardPile().add(active2.getAttachedTool());
        }
        p2.setActivePokemon(null);

        board.addLog("¡Doble Fuera de Combate simultáneo! " + active1.getTemplate().name() + " de " + p1.getUsername() + " y " + active2.getTemplate().name() + " de " + p2.getUsername() + " quedaron Fuera de Combate.");

        // Both draw prizes
        int p1Prizes = (active2.getTemplate().isEx() || active2.getTemplate().isMega()) ? 2 : 1;
        p1Prizes = Math.min(p1Prizes, p1.getPrizeCards().size());
        for (int i = 0; i < p1Prizes; i++) {
            if (!p1.getPrizeCards().isEmpty()) {
                p1.getHand().add(p1.getPrizeCards().remove(0));
            }
        }
        board.addLog(p1.getUsername() + " tomó " + p1Prizes + " carta(s) de Premio.");

        int p2Prizes = (active1.getTemplate().isEx() || active1.getTemplate().isMega()) ? 2 : 1;
        p2Prizes = Math.min(p2Prizes, p2.getPrizeCards().size());
        for (int i = 0; i < p2Prizes; i++) {
            if (!p2.getPrizeCards().isEmpty()) {
                p2.getHand().add(p2.getPrizeCards().remove(0));
            }
        }
        board.addLog(p2.getUsername() + " tomó " + p2Prizes + " carta(s) de Premio.");

        boolean p1HasBench = !p1.getBench().isEmpty();
        boolean p2HasBench = !p2.getBench().isEmpty();
        boolean p1TakenAllPrizes = p1.getPrizeCards().isEmpty();
        boolean p2TakenAllPrizes = p2.getPrizeCards().isEmpty();

        // Check if both players met victory conditions simultaneously
        boolean p1Wins = p1TakenAllPrizes || (!p2HasBench);
        boolean p2Wins = p2TakenAllPrizes || (!p1HasBench);

        if (p1Wins && p2Wins) {
            // Sudden death condition!
            board.addLog("Condición de victoria simultánea detectada. ¡Muerte Súbita!");
            // We set a special flag or trigger a restart setup in our board state or let facade know.
            // For domain check, we can set winnerId as "SUDDEN_DEATH" to signify this condition.
            board.setWinnerId("SUDDEN_DEATH");
        } else if (p1Wins) {
            board.setWinnerId(p1.getPlayerId());
            board.addLog("¡" + p1.getUsername() + " gana la partida!");
        } else if (p2Wins) {
            board.setWinnerId(p2.getPlayerId());
            board.addLog("¡" + p2.getUsername() + " gana la partida!");
        }
    }
}
