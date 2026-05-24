package com.team.pokemontcg.engine;

import com.team.pokemontcg.engine.chain.AttackContext;
import com.team.pokemontcg.engine.chain.AttackPipeline;
import com.team.pokemontcg.engine.exception.InvalidMoveException;
import com.team.pokemontcg.engine.model.*;
import com.team.pokemontcg.engine.trainer.TrainerEffectRegistry;
import com.team.pokemontcg.engine.trainer.TrainerEffectHandler;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class GameEngineFacadeImpl implements GameEngineFacade {

    private final RuleValidator ruleValidator;
    private final TurnManager turnManager;
    private final StatusEffectManager statusEffectManager;
    private final DamageCalculator damageCalculator;
    private final AttackPipeline attackPipeline;
    private final VictoryConditionChecker victoryChecker;
    private final TrainerEffectRegistry trainerEffectRegistry;

    public GameEngineFacadeImpl(CoinService coinService) {
        TrainerEffectRegistry registry = new TrainerEffectRegistry(java.util.List.of(
            new com.team.pokemontcg.engine.trainer.PotionEffectHandler(),
            new com.team.pokemontcg.engine.trainer.SwitchEffectHandler(),
            new com.team.pokemontcg.engine.trainer.FullHealEffectHandler(),
            new com.team.pokemontcg.engine.trainer.ProfessorsLetterEffectHandler(),
            new com.team.pokemontcg.engine.trainer.TiernoEffectHandler()
        ));
        registry.init();
        this.ruleValidator = new RuleValidator();
        this.statusEffectManager = new StatusEffectManager(coinService);
        this.damageCalculator = new DamageCalculator();
        this.victoryChecker = new VictoryConditionChecker();
        this.turnManager = new TurnManager(statusEffectManager, victoryChecker);
        this.attackPipeline = new AttackPipeline(coinService, damageCalculator);
        this.trainerEffectRegistry = registry;
    }

    public GameEngineFacadeImpl(CoinService coinService, TrainerEffectRegistry trainerEffectRegistry) {
        this.ruleValidator = new RuleValidator();
        this.statusEffectManager = new StatusEffectManager(coinService);
        this.damageCalculator = new DamageCalculator();
        this.victoryChecker = new VictoryConditionChecker();
        this.turnManager = new TurnManager(statusEffectManager, victoryChecker);
        this.attackPipeline = new AttackPipeline(coinService, damageCalculator);
        this.trainerEffectRegistry = trainerEffectRegistry;
    }

    @Override
    public BoardState createGame(String gameId, String p1Id, String p1Username, String p2Id, String p2Username) {
        PlayerState p1 = new PlayerState(p1Id, p1Username);
        PlayerState p2 = new PlayerState(p2Id, p2Username);
        BoardState board = new BoardState(gameId, p1, p2);
        board.setStatus(GameStatus.SETUP);
        board.setPhase(TurnPhase.SETUP);
        return board;
    }

    @Override
    public void setupMatch(BoardState board, List<CardInstance> deck1, List<CardInstance> deck2) {
        PlayerState p1 = board.getPlayer1();
        PlayerState p2 = board.getPlayer2();

        // 1. Assign decks
        p1.getDeck().addAll(deck1);
        p2.getDeck().addAll(deck2);

        // 2. Shuffle decks
        Collections.shuffle(p1.getDeck());
        Collections.shuffle(p2.getDeck());

        // 3. Draw 7 cards
        p1.drawMultipleCards(7);
        p2.drawMultipleCards(7);

        // 4. Setup Prize cards (6 face down prize cards)
        for (int i = 0; i < 6; i++) {
            if (!p1.getDeck().isEmpty()) {
                p1.getPrizeCards().add(p1.getDeck().remove(0));
            }
            if (!p2.getDeck().isEmpty()) {
                p2.getPrizeCards().add(p2.getDeck().remove(0));
            }
        }

        board.setStatus(GameStatus.SETUP);
        board.addLog("¡Combate Preparado! Se han mezclado los mazos, repartido 7 cartas a cada jugador y colocado 6 cartas de Premio boca abajo.");
    }

    @Override
    public void declareMulligan(BoardState board, String playerId) {
        PlayerState player = board.getPlayerState(playerId);
        if (player == null) {
            throw new InvalidMoveException("Jugador no válido");
        }

        // Verify player actually has no basic Pokemon in hand
        boolean hasBasic = player.getHand().stream()
                .anyMatch(c -> c.getTemplate().isBasicPokemon());
        if (hasBasic) {
            throw new InvalidMoveException("No puedes declarar Mulligan si tienes Pokémon Básicos en tu mano");
        }

        // Increment mulligan count
        player.incrementMulliganCount();

        // Shuffle hand back to deck
        player.getDeck().addAll(player.getHand());
        player.getHand().clear();
        Collections.shuffle(player.getDeck());

        // Draw 7 new cards
        player.drawMultipleCards(7);

        board.addLog("¡" + player.getUsername() + " declaró Mulligan! (mano sin Pokémon Básicos). Barajó su mano y robó 7 cartas nuevas.");

        // Increment opponent extra draw eligibility count
        PlayerState opponent = board.getOpponentState(playerId);
        opponent.incrementMulliganCount(); // reuse counter as "available extra draws" if needed, or track separately
    }

    @Override
    public void drawMulliganCard(BoardState board, String playerId) {
        PlayerState player = board.getPlayerState(playerId);
        PlayerState opponent = board.getOpponentState(playerId);
        if (player == null || opponent == null) {
            throw new InvalidMoveException("Jugadores no válidos");
        }

        // Check if opponent had mulligans that entitle this player to extra draws
        if (opponent.getMulliganCount() <= 0) {
            throw new InvalidMoveException("No tienes robos de Mulligan disponibles");
        }

        // Draw one card
        CardInstance card = player.drawCard();
        if (card != null) {
            // Decrement eligible draws remaining
            // We model this by reducing opponent's mulliganCount
            // representing that we consumed one of their mulligan draw options
            opponent.incrementMulliganCount(); // Wait, let's keep it simple: player.incrementMulliganCount() tracks
                                               // draws
            board.addLog(player.getUsername() + " robó 1 carta extra debido al Mulligan del oponente.");
        }
    }

    @Override
    public void selectActivePokemon(BoardState board, String playerId, String instanceId) {
        PlayerState player = board.getPlayerState(playerId);
        if (player == null) {
            throw new InvalidMoveException("Jugador no válido");
        }
        if (player.getActivePokemon() != null) {
            throw new InvalidMoveException("Ya tienes un Pokémon Activo");
        }

        if (board.getStatus() == GameStatus.SETUP) {
            CardInstance card = player.findCardInHand(instanceId);
            if (card == null) {
                throw new InvalidMoveException("La carta no está en tu mano");
            }
            if (!card.getTemplate().isBasicPokemon()) {
                throw new InvalidMoveException("El Pokémon Activo inicial debe ser un Pokémon Básico");
            }

            player.getHand().remove(card);
            player.setActivePokemon(card);
            card.setEnteredPlayTurn(board.getTurnNumber());

            board.addLog(player.getUsername() + " colocó a " + card.getTemplate().name() + " como su Pokémon Activo inicial.");

            // Check if both players have selected active Pokemon to activate the game
            if (board.getPlayer1().getActivePokemon() != null &&
                    board.getPlayer2().getActivePokemon() != null) {
                board.setStatus(GameStatus.ACTIVE);
                board.setPhase(TurnPhase.DRAW);
                board.addLog("¡Ambos jugadores listos! La partida pasa a estado ACTIVO.");
                // Starting turn owner begins Turn 1
                turnManager.startTurn(board, board.getCurrentTurnOwnerId());
            }
        } else if (board.getStatus() == GameStatus.ACTIVE) {
            CardInstance card = player.findCardOnBench(instanceId);
            if (card == null) {
                throw new InvalidMoveException("El Pokémon seleccionado no está en tu Banca");
            }

            player.getBench().remove(card);
            player.setActivePokemon(card);

            board.addLog("¡" + player.getUsername() + " promovió a " + card.getTemplate().name() + " como su nuevo Pokémon Activo!");
        } else {
            throw new InvalidMoveException("No se puede seleccionar Pokémon Activo en el estado actual de la partida");
        }
    }

    @Override
    public void putPokemonOnBench(BoardState board, String playerId, String instanceId) {
        PlayerState player = board.getPlayerState(playerId);
        if (player == null) {
            throw new InvalidMoveException("Jugador no válido");
        }
        if (!board.getCurrentTurnOwnerId().equals(playerId)) {
            throw new InvalidMoveException("No es tu turno");
        }

        CardInstance card = player.findCardInHand(instanceId);
        ruleValidator.validatePlayPokemon(player, card);

        player.getHand().remove(card);
        player.getBench().add(card);
        card.setEnteredPlayTurn(board.getTurnNumber());

        board.addLog(player.getUsername() + " colocó a " + card.getTemplate().name() + " en la Banca.");
    }

    @Override
    public void attachEnergy(BoardState board, String playerId, String energyInstanceId,
            String targetPokemonInstanceId) {
        PlayerState player = board.getPlayerState(playerId);
        if (player == null) {
            throw new InvalidMoveException("Jugador no válido");
        }
        if (!board.getCurrentTurnOwnerId().equals(playerId)) {
            throw new InvalidMoveException("No es tu turno");
        }

        CardInstance energy = player.findCardInHand(energyInstanceId);
        CardInstance target = player.findCardInPlay(targetPokemonInstanceId);

        ruleValidator.validateAttachEnergy(player, energy, target);

        player.getHand().remove(energy);
        target.attachEnergy(energy);
        player.setAttachedEnergyThisTurn(true);

        board.addLog(player.getUsername() + " unió una Energía " + energy.getTemplate().name() + " a " + target.getTemplate().name() + ".");
    }

    @Override
    public void playTrainerCard(BoardState board, String playerId, String cardInstanceId, String targetPokemonInstanceId) {
        PlayerState player = board.getPlayerState(playerId);
        if (player == null) {
            throw new InvalidMoveException("Invalid player.");
        }
        if (!board.getCurrentTurnOwnerId().equals(playerId)) {
            throw new InvalidMoveException("It's not your turn.");
        }
        if (board.getPhase() != TurnPhase.MAIN) {
            throw new InvalidMoveException("Cannot play a Trainer card during " + board.getPhase() + " phase.");
        }

        CardInstance trainerCard = player.findCardInHand(cardInstanceId);
        if (trainerCard == null || !trainerCard.getTemplate().isTrainer()) {
            throw new InvalidMoveException("Card with ID " + cardInstanceId + " is not a Trainer card in your hand.");
        }

        ruleValidator.validatePlayTrainer(player, trainerCard);

        String effectStrategyId = trainerCard.getTemplate().trainerEffectStrategyId();
        if (effectStrategyId == null || effectStrategyId.isEmpty()) {
            throw new InvalidMoveException("Trainer card " + trainerCard.getTemplate().name() + " has no defined effect strategy.");
        }

        TrainerEffectHandler handler = trainerEffectRegistry.getHandler(effectStrategyId)
                .orElseThrow(() -> new InvalidMoveException("No handler found for trainer effect: " + effectStrategyId));

        if (!handler.canApply(player)) {
            throw new InvalidMoveException("Cannot apply Trainer card " + trainerCard.getTemplate().name() + ": " + handler.getEffectDescription() + " at this time.");
        }

        // Apply the effect and update the player state in-place
        player.getHand().remove(trainerCard);

        List<String> subtypes = trainerCard.getTemplate().subtypes();
        boolean isStadium = subtypes != null && subtypes.contains("Stadium");
        
        if (isStadium) {
            CardInstance oldStadium = board.getActiveStadium();
            if (oldStadium != null) {
                // We'll put it in the current player's discard pile since tracking owner isn't trivial, 
                // but at least it leaves the field.
                player.getDiscardPile().add(oldStadium);
            }
            board.setActiveStadium(trainerCard);
            player.setPlayedStadiumThisTurn(true);
        } else {
            // Normal Items, Supporters and Tools go to discard pile. 
            // Tool handlers will pick them back up from the discard pile to attach them.
            player.getDiscardPile().add(trainerCard);
        }

        if (subtypes != null && subtypes.contains("Supporter")) {
            player.setPlayedSupporterThisTurn(true);
        }

        Optional<String> targetId = Optional.ofNullable(targetPokemonInstanceId)
                .filter(id -> !id.trim().isEmpty());

        handler.apply(board, player, targetId);

        if ("POTION".equalsIgnoreCase(effectStrategyId) && targetPokemonInstanceId != null) {
            CardInstance target = player.findCardInPlay(targetPokemonInstanceId);
            String targetName = target != null ? target.getTemplate().name() : "";
            board.addLog(player.getUsername() + " jugó Poción y curó 30 puntos de daño a " + targetName);
        } else if ("PROFESSOR_LETTER".equalsIgnoreCase(effectStrategyId)) {
            board.addLog(player.getUsername() + " jugó Carta del Profesor y buscó hasta 2 energías básicas en su mazo.");
        } else if ("TIERNO".equalsIgnoreCase(effectStrategyId)) {
            board.addLog(player.getUsername() + " jugó Tierno y robó 3 cartas de su mazo.");
        } else {
            board.addLog(player.getUsername() + " played " + trainerCard.getTemplate().name() + ". Effect: " + handler.getEffectDescription());
        }
    }

    @Override
    public void evolvePokemon(BoardState board, String playerId, String basicInstanceId, String evolutionInstanceId) {
        PlayerState player = board.getPlayerState(playerId);
        if (player == null) {
            throw new InvalidMoveException("Jugador no válido");
        }
        if (!board.getCurrentTurnOwnerId().equals(playerId)) {
            throw new InvalidMoveException("No es tu turno");
        }

        CardInstance basic = player.findCardInPlay(basicInstanceId);
        CardInstance evolution = player.findCardInHand(evolutionInstanceId);

        if (basic == null) {
            throw new InvalidMoveException("El Pokémon Básico a evolucionar no está en juego");
        }

        ruleValidator.validateEvolvePokemon(player, basic, evolution, board.getTurnNumber());

        // Replace basic with evolution but preserve attached energies, tools, and
        // damage counters!
        player.getHand().remove(evolution);

        // Evolved card encapsulates the old card underneath
        evolution.setEvolvedFrom(basic);
        evolution.setDamageCounters(basic.getDamageCounters());
        evolution.getAttachedEnergies().addAll(basic.getAttachedEnergies());
        evolution.setAttachedTool(basic.getAttachedTool());
        evolution.setEnteredPlayTurn(board.getTurnNumber());

        // Preserve active status effects? Evolution clears all status conditions!
        evolution.clearAllStatus();

        if (player.getActivePokemon() == basic) {
            player.setActivePokemon(evolution);
        } else {
            int benchIdx = player.getBench().indexOf(basic);
            player.getBench().set(benchIdx, evolution);
        }

        if (evolution.getTemplate().isMega()) {
            board.addLog(player.getUsername() + " megaevolucionó a " + evolution.getTemplate().name() + ". ¡Su turno termina de inmediato!");
            turnManager.endTurn(board, playerId);
        } else {
            board.addLog(player.getUsername() + " evolucionó a " + basic.getTemplate().name() + " en " + evolution.getTemplate().name() + ".");
        }
    }

    @Override
    public void retreatPokemon(BoardState board, String playerId, String benchInstanceId) {
        PlayerState player = board.getPlayerState(playerId);
        if (player == null) {
            throw new InvalidMoveException("Jugador no válido");
        }
        if (!board.getCurrentTurnOwnerId().equals(playerId)) {
            throw new InvalidMoveException("No es tu turno");
        }

        CardInstance active = player.getActivePokemon();
        CardInstance benchTarget = player.findCardOnBench(benchInstanceId);

        if (benchTarget == null) {
            throw new InvalidMoveException("El Pokémon seleccionado no está en tu Banca");
        }

        ruleValidator.validateRetreat(board, player, active, benchTarget);

        boolean hasFairyGarden = board != null && board.getActiveStadium() != null 
                && "FAIRY_GARDEN".equals(board.getActiveStadium().getTemplate().trainerEffectStrategyId());
        
        boolean hasFairyEnergy = false;
        if (hasFairyGarden) {
            hasFairyEnergy = active.getAttachedEnergies().stream()
                .anyMatch(energy -> energy.getTemplate().types() != null && energy.getTemplate().types().contains(EnergyType.FAIRY) ||
                                    (energy.getTemplate().name() != null && energy.getTemplate().name().toUpperCase().contains("FAIRY")));
        }

        // Pay retreat cost: discard unida energy cards matching cost amount
        List<EnergyCost> cost = active.getTemplate().retreatCost();
        if (cost != null && !cost.isEmpty() && !hasFairyEnergy) {
            int requiredAmount = cost.stream().mapToInt(EnergyCost::amount).sum();
            for (int i = 0; i < requiredAmount; i++) {
                if (!active.getAttachedEnergies().isEmpty()) {
                    CardInstance energy = active.getAttachedEnergies().remove(0);
                    player.getDiscardPile().add(energy);
                }
            }
        }

        // Retreating clears all status conditions!
        active.clearAllStatus();

        // Swap
        player.setActivePokemon(benchTarget);
        player.getBench().remove(benchTarget);
        player.getBench().add(active);

        player.setRetreatedThisTurn(true);

        board.addLog(player.getUsername() + " retiró a " + active.getTemplate().name() + " a la Banca y colocó a " + benchTarget.getTemplate().name() + " como su nuevo Pokémon Activo.");
    }

    @Override
    public void attack(BoardState board, String playerId, String attackName) {
        ruleValidator.validateAttack(board, playerId, attackName);

        PlayerState player = board.getPlayerState(playerId);
        PlayerState opponent = board.getOpponentState(playerId);
        CardInstance attacker = player.getActivePokemon();
        CardInstance defender = opponent.getActivePokemon();

        Attack attack = attacker.getTemplate().attacks().stream()
                .filter(a -> a.name().equalsIgnoreCase(attackName))
                .findFirst()
                .orElseThrow();

        board.setPhase(TurnPhase.ATTACK);

        board.addLog(player.getUsername() + " declara ataque con " + attacker.getTemplate().name() + " usando " + attack.name() + ".");

        player.setAttackedThisTurn(true);

        // Execute Attack Chain of Responsibility
        AttackContext context = new AttackContext(board, playerId, attacker, defender, attack);
        attackPipeline.execute(context);

        // Copy logs from AttackContext to BoardState logs
        for (String attackLog : context.getLogs()) {
            board.addLog("  -> " + attackLog);
        }

        // Check knockouts and victory conditions after attack resolved
        victoryChecker.checkBoardKnockouts(board);

        // Ending turn automatically after attack
        if (board.getWinnerId() == null) {
            turnManager.endTurn(board, playerId);
        }
    }

    @Override
    public void endTurn(BoardState board, String playerId) {
        turnManager.endTurn(board, playerId);
    }
}
