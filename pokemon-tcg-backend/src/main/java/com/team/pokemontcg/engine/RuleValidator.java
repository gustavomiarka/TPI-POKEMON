package com.team.pokemontcg.engine;

import com.team.pokemontcg.engine.exception.InvalidMoveException;
import com.team.pokemontcg.engine.model.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * RuleValidator is responsible for validating all players' intents and actions
 * against the official rules of the Pokémon TCG Game.
 * All validation is executed strictly server-side to prevent client-side exploits.
 */
public class RuleValidator {

    /**
     * Validates if a Basic Pokémon card can be placed onto the bench.
     *
     * @param player The player initiating the placement.
     * @param card   The Pokémon card instance to place.
     * @throws InvalidMoveException if the card is not in hand, not basic, or the bench is full.
     */
    public void validatePlayPokemon(PlayerState player, CardInstance card) {
        if (!player.getHand().contains(card)) {
            throw new InvalidMoveException("La carta no está en tu mano");
        }
        if (!card.getTemplate().isBasicPokemon()) {
            throw new InvalidMoveException("Solo puedes jugar Pokémon Básicos en la Banca");
        }
        if (player.getBench().size() >= 5) {
            throw new InvalidMoveException("Tu Banca está llena (máximo 5 Pokémon)");
        }
    }

    /**
     * Validates if a Pokémon in play can be evolved with an evolution card from hand.
     *
     * @param player             The player initiating the evolution.
     * @param basic              The basic or intermediate Pokémon card instance currently in play.
     * @param evolution          The Stage 1 or Stage 2 evolution card instance from hand.
     * @param currentTurnNumber  The current turn counter of the game.
     * @throws InvalidMoveException if evolution is attempted on turn 1, basic isn't in play,
     *                              evolution card isn't in hand, evolution has an invalid chain,
     *                              or the target entered play on the current turn.
     */
    public void validateEvolvePokemon(PlayerState player, CardInstance basic, CardInstance evolution, int currentTurnNumber) {
        if (currentTurnNumber == 1) {
            throw new InvalidMoveException("No se puede evolucionar en el primer turno de la partida");
        }
        if (!player.getHand().contains(evolution)) {
            throw new InvalidMoveException("La carta de evolución no está en tu mano");
        }
        if (!evolution.getTemplate().isEvolution()) {
            throw new InvalidMoveException("La carta seleccionada no es una carta de evolución (Fase 1 o Fase 2)");
        }
        
        // Check if the basic Pokemon is in play
        boolean inBench = player.getBench().contains(basic);
        boolean isActive = player.getActivePokemon() == basic;
        if (!inBench && !isActive) {
            throw new InvalidMoveException("El Pokémon Básico a evolucionar no está en juego");
        }

        // Evolution turn restriction: not on the same turn it entered play
        if (basic.getEnteredPlayTurn() == currentTurnNumber) {
            throw new InvalidMoveException("No puedes evolucionar un Pokémon en el mismo turno en el que entró en juego");
        }

        // Validate evolution relationship
        List<String> subtypes = evolution.getTemplate().subtypes();
        String evolvesFrom = null;
        for (String subtype : subtypes) {
            if (subtype.startsWith("Evolves from ")) {
                evolvesFrom = subtype.replace("Evolves from ", "").trim();
            }
        }
        
        // If we can't find direct "Evolves from" from pokemontcg.io JSON format, let's look at the basic's name
        if (evolvesFrom != null && !basic.getTemplate().name().equalsIgnoreCase(evolvesFrom)) {
            throw new InvalidMoveException("Este Pokémon no evoluciona en " + evolution.getTemplate().name());
        }

        // Mega Evolution restriction: must evolve from an EX Pokemon
        if (evolution.getTemplate().isMega() && !basic.getTemplate().isEx()) {
            throw new InvalidMoveException("Un Pokémon Megaevolución solo puede evolucionar de un Pokémon-EX");
        }
    }

    /**
     * Validates if an Energy card from hand can be attached to a target Pokémon in play.
     *
     * @param player The player attempting to attach energy.
     * @param energy The energy card instance from hand.
     * @param target The target Pokémon instance in play (active or bench).
     * @throws InvalidMoveException if the energy is not in hand, the target is not in play,
     *                              or the player has already attached energy this turn.
     */
    public void validateAttachEnergy(PlayerState player, CardInstance energy, CardInstance target) {
        if (!player.getHand().contains(energy)) {
            throw new InvalidMoveException("La energía no está en tu mano");
        }
        if (!energy.getTemplate().isEnergy()) {
            throw new InvalidMoveException("La carta seleccionada no es una Energía");
        }
        if (player.getActivePokemon() != target && !player.getBench().contains(target)) {
            throw new InvalidMoveException("El Pokémon objetivo no está en juego");
        }
        
        // Rules say: play max 1 energy per turn (applies to standard attach action)
        if (player.hasAttachedEnergyThisTurn()) {
            throw new InvalidMoveException("Ya has unido una Energía en este turno");
        }
    }

    /**
     * Validates if a Trainer card (Item, Supporter, or Stadium) can be played from hand.
     *
     * @param player  The player attempting to play the Trainer card.
     * @param trainer The Trainer card instance from hand.
     * @throws InvalidMoveException if the trainer is not in hand, not a Trainer type, or violates
     *                              the 1 Supporter or 1 Stadium per turn restriction.
     */
    public void validatePlayTrainer(PlayerState player, CardInstance trainer) {
        if (!player.getHand().contains(trainer)) {
            throw new InvalidMoveException("La carta de Entrenador no está en tu mano");
        }
        if (!trainer.getTemplate().isTrainer()) {
            throw new InvalidMoveException("La carta seleccionada no es una carta de Entrenador");
        }

        // Restricciones de tipo de Entrenador
        List<String> subtypes = trainer.getTemplate().subtypes();
        if (subtypes.contains("Supporter") && player.hasPlayedSupporterThisTurn()) {
            throw new InvalidMoveException("Solo puedes jugar 1 carta de Partidario por turno");
        }
        if (subtypes.contains("Stadium") && player.hasPlayedStadiumThisTurn()) {
            throw new InvalidMoveException("Solo puedes jugar 1 carta de Estadio por turno");
        }
    }

    /**
     * Validates if the active Pokémon can retreat to swap with a target bench Pokémon.
     *
     * @param player      The player attempting the retreat.
     * @param active      The active Pokémon card instance in play.
     * @param benchTarget The target bench Pokémon card instance.
     * @throws InvalidMoveException if active or bench target are invalid, retreat was already
     *                              performed this turn, active is Sleep or Paralyzed, or the active
     *                              Pokémon has insufficient energy attached to pay the cost.
     */
    public void validateRetreat(BoardState board, PlayerState player, CardInstance active, CardInstance benchTarget) {
        if (player.getActivePokemon() != active) {
            throw new InvalidMoveException("El Pokémon a retirar no es tu Pokémon Activo");
        }
        if (!player.getBench().contains(benchTarget)) {
            throw new InvalidMoveException("El Pokémon objetivo no está en la Banca");
        }
        if (player.hasRetreatedThisTurn()) {
            throw new InvalidMoveException("Ya has retirado a tu Pokémon Activo en este turno");
        }
        
        // Special conditions check
        if (active.hasStatus(StatusEffect.SLEEP)) {
            throw new InvalidMoveException("Un Pokémon Dormido no puede retirarse");
        }
        if (active.hasStatus(StatusEffect.PARALYSIS)) {
            throw new InvalidMoveException("Un Pokémon Paralizado no puede retirarse");
        }

        // Check for FAIRY_GARDEN stadium effect
        boolean hasFairyGarden = board != null && board.getActiveStadium() != null 
                && "FAIRY_GARDEN".equals(board.getActiveStadium().getTemplate().trainerEffectStrategyId());
        
        boolean hasFairyEnergy = false;
        if (hasFairyGarden) {
            hasFairyEnergy = active.getAttachedEnergies().stream()
                .anyMatch(energy -> energy.getTemplate().types() != null && energy.getTemplate().types().contains(EnergyType.FAIRY) ||
                                    (energy.getTemplate().name() != null && energy.getTemplate().name().toUpperCase().contains("FAIRY")));
        }

        // Retreat cost check
        List<EnergyCost> cost = active.getTemplate().retreatCost();
        if (cost != null && !cost.isEmpty() && !hasFairyEnergy) {
            // Count total attached energy amount vs cost
            int totalAttached = active.getAttachedEnergies().size();
            int requiredAmount = cost.stream().mapToInt(EnergyCost::amount).sum();
            if (totalAttached < requiredAmount) {
                throw new InvalidMoveException("No tienes suficiente Energía unida para pagar el costo de retirada de " + requiredAmount);
            }
        }
    }

    /**
     * Validates if a player's active Pokémon can initiate a specific attack.
     *
     * @param board      The global state of the game board.
     * @param playerId   The identifier of the player attempting the attack.
     * @param attackName The name of the attack announced.
     * @throws InvalidMoveException if the player or active are invalid, it's not the player's turn,
     *                              phase is not MAIN, player starts first and attempts to attack on turn 1,
     *                              the attack doesn't exist, or energy costs are not satisfied.
     */
    public void validateAttack(BoardState board, String playerId, String attackName) {
        PlayerState player = board.getPlayerState(playerId);
        if (player == null) {
            throw new InvalidMoveException("El jugador no pertenece a esta partida");
        }
        if (!board.getCurrentTurnOwnerId().equals(playerId)) {
            throw new InvalidMoveException("No es tu turno");
        }
        if (board.getPhase() != TurnPhase.MAIN) {
            throw new InvalidMoveException("Solo puedes atacar en la fase MAIN");
        }
        if (board.getTurnNumber() == 1 && board.getPlayer1().getPlayerId().equals(playerId)) {
            throw new InvalidMoveException("El jugador inicial no puede atacar en su primer turno");
        }
        if (player.hasAttackedThisTurn()) {
            throw new InvalidMoveException("Ya has atacado en este turno");
        }
        
        CardInstance active = player.getActivePokemon();
        if (active == null) {
            throw new InvalidMoveException("No tienes un Pokémon Activo para atacar");
        }

        // Special conditions check: SLEEP and PARALYSIS prevent attacking
        if (active.hasStatus(StatusEffect.SLEEP)) {
            throw new InvalidMoveException("An active Pokémon that is Asleep cannot attack");
        }
        if (active.hasStatus(StatusEffect.PARALYSIS)) {
            throw new InvalidMoveException("An active Pokémon that is Paralyzed cannot attack");
        }

        Attack attack = active.getTemplate().attacks().stream()
                .filter(a -> a.name().equalsIgnoreCase(attackName))
                .findFirst()
                .orElseThrow(() -> new InvalidMoveException("El Pokémon no posee el ataque: " + attackName));

        // Validate energy cost
        validateEnergyCost(active.getAttachedEnergies(), attack.cost());
    }

    /**
     * Internal method to validate if the list of attached energies satisfies the attack's cost.
     *
     * @param attached The list of energy card instances unpleated on the Pokémon.
     * @param cost     The required energy cost template of the attack.
     * @throws InvalidMoveException if required specific types or colorless sums are not satisfied.
     */
    private void validateEnergyCost(List<CardInstance> attached, List<EnergyCost> cost) {
        if (cost == null || cost.isEmpty()) {
            return;
        }

        // Map attached energies by type
        Map<EnergyType, Integer> attachedCount = new HashMap<>();
        for (CardInstance energyCard : attached) {
            // Assume we can determine energy type from card name or template
            // For simple implementation, basic energy has type in cardTemplate types
            List<EnergyType> types = energyCard.getTemplate().types();
            if (types == null || types.isEmpty()) {
                // Fallback to name-based resolution
                String name = energyCard.getTemplate().name();
                if (name != null) {
                    String upperName = name.toUpperCase();
                    for (EnergyType et : EnergyType.values()) {
                        if (upperName.contains(et.name())) {
                            types = List.of(et);
                            break;
                        }
                    }
                }
            }

            if (types != null && !types.isEmpty()) {
                EnergyType type = types.get(0);
                attachedCount.put(type, attachedCount.getOrDefault(type, 0) + 1);
            }
        }

        // Copy cost count requirements
        Map<EnergyType, Integer> requiredCount = new HashMap<>();
        int requiredColorless = 0;

        for (EnergyCost req : cost) {
            if (req.type() == EnergyType.COLORLESS) {
                requiredColorless += req.amount();
            } else {
                requiredCount.put(req.type(), requiredCount.getOrDefault(req.type(), 0) + req.amount());
            }
        }

        // First validate specific color requirements
        for (Map.Entry<EnergyType, Integer> entry : requiredCount.entrySet()) {
            EnergyType type = entry.getKey();
            int required = entry.getValue();
            int possessed = attachedCount.getOrDefault(type, 0);
            if (possessed < required) {
                throw new InvalidMoveException("No tienes suficiente Energía " + type + " unida (requerido: " + required + ", tienes: " + possessed + ")");
            }
            // Consume possessed specific energy
            attachedCount.put(type, possessed - required);
        }

        // Then validate remaining energies satisfy Colorless requirements
        int totalRemaining = attachedCount.values().stream().mapToInt(Integer::intValue).sum();
        if (totalRemaining < requiredColorless) {
            throw new InvalidMoveException("No tienes suficiente Energía para cubrir el costo Incoloro (requerido incoloro: " + requiredColorless + ", tienes restantes: " + totalRemaining + ")");
        }
    }
}

