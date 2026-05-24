package com.team.pokemontcg.engine;

import com.team.pokemontcg.dto.CoinFlipResult;
import com.team.pokemontcg.engine.model.CardInstance;
import com.team.pokemontcg.engine.model.StatusEffect;
import com.team.pokemontcg.engine.model.BoardState;


/**
 * StatusEffectManager handles applying, removing, clearing, and executing the resolution
 * steps of all special conditions (Dormido, Quemado, Confundido, Paralizado, Envenenado)
 * between turns for active Pokémon.
 */
public class StatusEffectManager {

    private final CoinService coinService;

    /**
     * Constructs a StatusEffectManager with the given CoinService.
     *
     * @param coinService The coin tossing service used to evaluate Burn and Sleep effects.
     */
    public StatusEffectManager(CoinService coinService) {
        this.coinService = coinService;
    }

    /**
     * Applies a special condition to the specified Pokémon.
     *
     * @param pokemon The target Pokémon instance.
     * @param effect  The special condition to apply.
     */
    public void applyStatus(CardInstance pokemon, StatusEffect effect) {
        pokemon.applyStatus(effect);
    }

    /**
     * Removes a specific special condition from the specified Pokémon.
     *
     * @param pokemon The target Pokémon instance.
     * @param effect  The special condition to remove.
     */
    public void removeStatus(CardInstance pokemon, StatusEffect effect) {
        pokemon.removeStatus(effect);
    }

    /**
     * Clears all special conditions from the specified Pokémon (e.g. upon retreat or evolution).
     *
     * @param pokemon The target Pokémon instance.
     */
    public void clearAllStatus(CardInstance pokemon) {
        pokemon.clearAllStatus();
    }

    /**
     * Executes the inter-turn processing of special conditions in the official order:
     * (1) Envenenado -> (2) Quemado -> (3) Dormido -> (4) Paralizado.
     * Evaluates coin tosses and applies appropriate damage counters or condition removals.
     *
     * @param pokemon The active Pokémon instance to process.
     */
    public void processBetweenTurns(CardInstance pokemon) {
        processBetweenTurns(pokemon, null, "");
    }

    /**
     * Executes the inter-turn processing of special conditions with detailed logging.
     *
     * @param pokemon  The active Pokémon instance to process.
     * @param board    The board state where logs will be appended.
     * @param username The owner username of the active Pokémon.
     */
    public void processBetweenTurns(CardInstance pokemon, BoardState board, String username) {
        if (pokemon == null) {
            return;
        }

        // Processing order: (1) Poison -> (2) Burn -> (3) Sleep -> (4) Paralysis

        // 1. Poison
        if (pokemon.hasStatus(StatusEffect.POISON)) {
            pokemon.addDamageCounters(1); // 1 counter = 10 damage
            if (board != null) {
                board.addLog("¡" + pokemon.getTemplate().name() + " de " + username + " recibe 10 puntos de daño por Envenenamiento entre turnos!");
            }
        }

        // 2. Burn
        if (pokemon.hasStatus(StatusEffect.BURN)) {
            if (board != null) {
                board.addLog("Chequeando Quemadura para " + pokemon.getTemplate().name() + " de " + username + ". Lanzando moneda...");
            }
            boolean coinFlip = coinService.flip();
            if (board != null) {
                String ownerId = "";
                if (board.getPlayer1().getActivePokemon() == pokemon) {
                    ownerId = board.getPlayer1().getPlayerId();
                } else if (board.getPlayer2().getActivePokemon() == pokemon) {
                    ownerId = board.getPlayer2().getPlayerId();
                }
                board.setLastCoinFlip(new CoinFlipResult(ownerId, "BURN_CHECK", coinFlip, System.currentTimeMillis()));
            }
            if (!coinFlip) { // Cruz (tails) -> receives 2 damage counters
                pokemon.addDamageCounters(2);
                if (board != null) {
                    board.addLog("Cruz! " + pokemon.getTemplate().name() + " recibe 20 puntos de daño por Quemadura.");
                }
            } else {
                if (board != null) {
                    board.addLog("Cara! No recibe daño por Quemadura.");
                }
            }
        }

        // 3. Sleep
        if (pokemon.hasStatus(StatusEffect.SLEEP)) {
            if (board != null) {
                board.addLog("Chequeando si " + pokemon.getTemplate().name() + " de " + username + " se despierta. Lanzando moneda...");
            }
            boolean coinFlip = coinService.flip();
            if (board != null) {
                String ownerId = "";
                if (board.getPlayer1().getActivePokemon() == pokemon) {
                    ownerId = board.getPlayer1().getPlayerId();
                } else if (board.getPlayer2().getActivePokemon() == pokemon) {
                    ownerId = board.getPlayer2().getPlayerId();
                }
                board.setLastCoinFlip(new CoinFlipResult(ownerId, "SLEEP_CHECK", coinFlip, System.currentTimeMillis()));
            }
            if (coinFlip) { // Cara (heads) -> wakes up
                pokemon.removeStatus(StatusEffect.SLEEP);
                if (board != null) {
                    board.addLog("Cara! " + pokemon.getTemplate().name() + " se ha despertado.");
                }
            } else {
                if (board != null) {
                    board.addLog("Cruz! " + pokemon.getTemplate().name() + " sigue Dormido.");
                }
            }
        }


        // 4. Paralysis
        if (pokemon.hasStatus(StatusEffect.PARALYSIS)) {
            // Cured automatically between turns at the end of the turn it was paralyzed
            pokemon.removeStatus(StatusEffect.PARALYSIS);
            if (board != null) {
                board.addLog(pokemon.getTemplate().name() + " de " + username + " se recuperó de la Parálisis.");
            }
        }
    }
}

