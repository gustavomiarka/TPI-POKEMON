package com.team.pokemontcg.service;

import com.team.pokemontcg.dto.GameActionRequest;
import com.team.pokemontcg.engine.model.*;
import com.team.pokemontcg.entity.BotMemory;
import com.team.pokemontcg.repository.BotMemoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service representing the AI Bot controller for Pokemon TCG Digital.
 * Implements three difficulty levels: Easy, Medium, and Hard (AI/Learning based).
 * Fully developed and documented in English as per rules.
 */
@Service
public class BotService {

    private static final Logger log = LoggerFactory.getLogger(BotService.class);
    private final BotMemoryRepository botMemoryRepository;
    private final SecureRandom random = new SecureRandom();

    // Default weight parameters for the Hard Bot heuristic function
    private static final double DEFAULT_PRIZE_WEIGHT_BOT = 150.0;
    private static final double DEFAULT_PRIZE_WEIGHT_PLAYER = 150.0;
    private static final double DEFAULT_HP_WEIGHT_BOT = 2.0;
    private static final double DEFAULT_HP_WEIGHT_PLAYER = 1.5;
    private static final double DEFAULT_ENERGY_WEIGHT_BOT = 10.0;

    public BotService(BotMemoryRepository botMemoryRepository) {
        this.botMemoryRepository = botMemoryRepository;
    }

    /**
     * Computes the next logical action for the Bot based on current board state and difficulty.
     * Returns null if no action is needed or possible.
     */
    public GameActionRequest computeNextAction(BoardState board, String botPlayerId, String difficulty) {
        List<BotMemory> preloadedMemories = Collections.emptyList();
        if ("HARD".equalsIgnoreCase(difficulty)) {
            PlayerState opponent = board.getOpponentState(botPlayerId);
            if (opponent != null) {
                preloadedMemories = botMemoryRepository.findByUserId(opponent.getPlayerId());
            }
        }

        synchronized (board) {
            PlayerState botPlayer = board.getPlayerState(botPlayerId);
            PlayerState opponentPlayer = board.getOpponentState(botPlayerId);

            if (botPlayer == null || opponentPlayer == null) {
                return null;
            }

            // --- 1. SETUP PHASE ---
            if (board.getStatus() == GameStatus.SETUP) {
                // If active pokemon is not selected, select one or declare mulligan
                if (botPlayer.getActivePokemon() == null) {
                    List<CardInstance> basics = botPlayer.getHand().stream()
                            .filter(c -> c.getTemplate().isBasicPokemon())
                            .collect(Collectors.toList());

                    if (basics.isEmpty()) {
                        log.info("Bot {} has no basics in hand. Declaring Mulligan.", botPlayerId);
                        return new GameActionRequest("DECLARE_MULLIGAN", botPlayerId, null, null, null);
                    }

                    // Select basic pokemon
                    CardInstance chosenBasic;
                    if ("EASY".equalsIgnoreCase(difficulty)) {
                        chosenBasic = basics.get(0);
                    } else {
                        // Medium/Hard: Select basic with highest HP
                        chosenBasic = basics.stream()
                                .max(Comparator.comparingInt(c -> c.getTemplate().hp()))
                                .orElse(basics.get(0));
                    }
                    log.info("Bot {} selecting active Pokémon: {}", botPlayerId, chosenBasic.getTemplate().name());
                    return new GameActionRequest("SELECT_ACTIVE", botPlayerId, chosenBasic.getInstanceId(), null, null);
                }

                // If active Pokémon is set, check if bot can draw extra card due to opponent mulligans
                int opponentMulligans = opponentPlayer.getMulliganCount();
                int myMulligans = botPlayer.getMulliganCount();
                if (opponentMulligans > myMulligans) {
                    log.info("Bot {} drawing mulligan card due to opponent's extra mulligans.", botPlayerId);
                    return new GameActionRequest("DRAW_MULLIGAN_CARD", botPlayerId, null, null, null);
                }

                return null; // Setup complete for bot, waiting for player
            }

            // --- 2. ACTIVE COMBAT STATE: KO REPLACEMENT CHECK ---
            if (board.getStatus() == GameStatus.ACTIVE && botPlayer.getActivePokemon() == null) {
                if (!botPlayer.getBench().isEmpty()) {
                    CardInstance chosenBench;
                    if ("EASY".equalsIgnoreCase(difficulty)) {
                        chosenBench = botPlayer.getBench().get(0);
                    } else {
                        // Medium/Hard: Select the bench Pokémon with the highest remaining HP
                        chosenBench = botPlayer.getBench().stream()
                                .max(Comparator.comparingInt(CardInstance::getRemainingHP))
                                .orElse(botPlayer.getBench().get(0));
                    }
                    log.info("Bot {} replacing knocked-out active Pokémon with bench Pokémon: {}", 
                            botPlayerId, chosenBench.getTemplate().name());
                    return new GameActionRequest("SELECT_ACTIVE", botPlayerId, chosenBench.getInstanceId(), null, null);
                }
            }

            // --- 3. ACTIVE COMBAT TURN ---
            if (board.getStatus() != GameStatus.ACTIVE || !board.getCurrentTurnOwnerId().equals(botPlayerId)) {
                return null; // Not bot's active turn
            }

            // Turn is active, draw is handled automatically. Choose based on difficulty:
            if ("EASY".equalsIgnoreCase(difficulty)) {
                return computeEasyAction(board, botPlayer, botPlayerId);
            } else if ("MEDIUM".equalsIgnoreCase(difficulty)) {
                return computeMediumAction(board, botPlayer, botPlayerId);
            } else {
                return computeHardAction(board, botPlayer, opponentPlayer, botPlayerId, preloadedMemories);
            }
        }
    }

    /**
     * Easy Difficulty: Random movements.
     */
    private GameActionRequest computeEasyAction(BoardState board, PlayerState botPlayer, String botPlayerId) {
        // 1. Can we attack? Attack first if satisfied
        CardInstance active = botPlayer.getActivePokemon();
        if (active != null) {
            List<Attack> usableAttacks = active.getTemplate().attacks().stream()
                    .filter(att -> canSatisfyEnergyCost(active.getAttachedEnergies(), att.cost()))
                    .collect(Collectors.toList());

            // First turn restriction: player who goes first cannot attack on turn 1
            boolean canAttack = !(board.getTurnNumber() == 1 && board.getPlayer1().getPlayerId().equals(botPlayerId));
            if (canAttack && !usableAttacks.isEmpty()) {
                Attack att = usableAttacks.get(random.nextInt(usableAttacks.size()));
                log.info("Bot Easy attacking with: {}", att.name());
                return new GameActionRequest("ATTACK", botPlayerId, null, null, att.name());
            }
        }

        // 2. Play basic pokemon to bench
        List<CardInstance> handBasics = botPlayer.getHand().stream()
                .filter(c -> c.getTemplate().isBasicPokemon())
                .collect(Collectors.toList());
        if (!handBasics.isEmpty() && botPlayer.getBench().size() < 5 && random.nextDouble() < 0.7) {
            CardInstance basic = handBasics.get(random.nextInt(handBasics.size()));
            return new GameActionRequest("PLAY_POKEMON", botPlayerId, basic.getInstanceId(), null, null);
        }

        // 3. Attach Energy (Max 1 per turn)
        if (!botPlayer.hasAttachedEnergyThisTurn()) {
            List<CardInstance> handEnergy = botPlayer.getHand().stream()
                    .filter(c -> c.getTemplate().isEnergy())
                    .collect(Collectors.toList());
            if (!handEnergy.isEmpty() && random.nextDouble() < 0.8) {
                CardInstance energy = handEnergy.get(random.nextInt(handEnergy.size()));
                // Find all Pokémon in play
                List<CardInstance> targets = new ArrayList<>();
                if (botPlayer.getActivePokemon() != null) targets.add(botPlayer.getActivePokemon());
                targets.addAll(botPlayer.getBench());
                if (!targets.isEmpty()) {
                    CardInstance target = targets.get(random.nextInt(targets.size()));
                    return new GameActionRequest("ATTACH_ENERGY", botPlayerId, energy.getInstanceId(), target.getInstanceId(), null);
                }
            }
        }

        // 4. Default: End Turn
        log.info("Bot Easy ending turn.");
        return new GameActionRequest("END_TURN", botPlayerId, null, null, null);
    }

    /**
     * Medium Difficulty: Defensive tactics, curatives, retreats.
     */
    private GameActionRequest computeMediumAction(BoardState board, PlayerState botPlayer, String botPlayerId) {
        CardInstance active = botPlayer.getActivePokemon();

        // 1. Play basic Pokémon to bench to guarantee a backup
        List<CardInstance> handBasics = botPlayer.getHand().stream()
                .filter(c -> c.getTemplate().isBasicPokemon())
                .collect(Collectors.toList());
        if (!handBasics.isEmpty() && botPlayer.getBench().size() < 5) {
            CardInstance basic = handBasics.stream()
                    .max(Comparator.comparingInt(c -> c.getTemplate().hp()))
                    .orElse(handBasics.get(0));
            return new GameActionRequest("PLAY_POKEMON", botPlayerId, basic.getInstanceId(), null, null);
        }

        // 2. Play curatives if needed (e.g. Potion Trainer)
        List<CardInstance> handTrainers = botPlayer.getHand().stream()
                .filter(c -> c.getTemplate().isTrainer())
                .collect(Collectors.toList());
        Optional<CardInstance> potionOpt = handTrainers.stream()
                .filter(c -> "Potion".equalsIgnoreCase(c.getTemplate().name()))
                .findFirst();
        if (potionOpt.isPresent()) {
            CardInstance trainer = potionOpt.get();
            // Find a damaged Pokemon
            List<CardInstance> damagedList = new ArrayList<>();
            if (active != null && active.getDamageCounters() > 0) damagedList.add(active);
            botPlayer.getBench().stream()
                    .filter(b -> b.getDamageCounters() > 0)
                    .forEach(damagedList::add);

            if (!damagedList.isEmpty()) {
                CardInstance target = damagedList.stream()
                        .max(Comparator.comparingInt(CardInstance::getDamageCounters))
                        .get();
                return new GameActionRequest("PLAY_TRAINER", botPlayerId, trainer.getInstanceId(), target.getInstanceId(), null);
            }
        }

        // 3. Retreat strategic action (Active low HP and has bench backup)
        if (active != null && active.getRemainingHP() < (active.getHP() * 0.3) && !botPlayer.getBench().isEmpty() && !botPlayer.hasRetreatedThisTurn()) {
            // Check retreat cost satisfied
            List<EnergyCost> cost = active.getTemplate().retreatCost();
            int requiredAmount = cost != null ? cost.stream().mapToInt(EnergyCost::amount).sum() : 0;
            if (active.getAttachedEnergies().size() >= requiredAmount) {
                // Find healthiest bench Pokémon
                CardInstance healthyBackup = botPlayer.getBench().stream()
                        .max(Comparator.comparingInt(CardInstance::getRemainingHP))
                        .get();
                if (healthyBackup.getRemainingHP() > (healthyBackup.getHP() * 0.5)) {
                    log.info("Bot Medium retreating low HP active Pokémon: {}", active.getTemplate().name());
                    return new GameActionRequest("RETREAT", botPlayerId, active.getInstanceId(), healthyBackup.getInstanceId(), null);
                }
            }
        }

        // 4. Attach Energy wisely
        if (!botPlayer.hasAttachedEnergyThisTurn()) {
            List<CardInstance> handEnergy = botPlayer.getHand().stream()
                    .filter(c -> c.getTemplate().isEnergy())
                    .collect(Collectors.toList());
            if (!handEnergy.isEmpty()) {
                CardInstance energy = handEnergy.get(0);
                CardInstance target = active;
                // If active is full of energy, attach to healthiest backup
                if (active != null && satisfiesAllAttacksCost(active)) {
                    target = botPlayer.getBench().stream()
                            .max(Comparator.comparingInt(CardInstance::getRemainingHP))
                            .orElse(active);
                }
                if (target != null) {
                    return new GameActionRequest("ATTACH_ENERGY", botPlayerId, energy.getInstanceId(), target.getInstanceId(), null);
                }
            }
        }

        // 5. Attack if possible with highest damage
        if (active != null) {
            List<Attack> usableAttacks = active.getTemplate().attacks().stream()
                    .filter(att -> canSatisfyEnergyCost(active.getAttachedEnergies(), att.cost()))
                    .collect(Collectors.toList());

            boolean canAttack = !(board.getTurnNumber() == 1 && board.getPlayer1().getPlayerId().equals(botPlayerId));
            if (canAttack && !usableAttacks.isEmpty()) {
                Attack bestAttack = usableAttacks.stream()
                        .max(Comparator.comparingInt(Attack::baseDamage))
                        .get();
                log.info("Bot Medium attacking with best damage: {}", bestAttack.name());
                return new GameActionRequest("ATTACK", botPlayerId, null, null, bestAttack.name());
            }
        }

        // 6. Default: End turn
        log.info("Bot Medium ending turn.");
        return new GameActionRequest("END_TURN", botPlayerId, null, null, null);
    }

    /**
     * Hard Difficulty: Heuristic scores, dynamic learning adjustment, and Softmax action selection.
     */
    private GameActionRequest computeHardAction(BoardState board, PlayerState botPlayer, PlayerState opponentPlayer, String botPlayerId, List<BotMemory> memories) {
        // A. Load opponent player's persistent playstyle memories
        double opponentAggressiveness = getMetricValue(memories, "AGGRESSIVENESS_INDEX", 0.5);
        double opponentEnergyHoarding = getMetricValue(memories, "ENERGY_HOARDING_TENDENCY", 0.5);

        // B. Adapt heuristic weights based on opponent's profile
        double prizeWeightBot = DEFAULT_PRIZE_WEIGHT_BOT;
        double prizeWeightPlayer = DEFAULT_PRIZE_WEIGHT_PLAYER;
        double hpWeightBot = DEFAULT_HP_WEIGHT_BOT;
        double hpWeightPlayer = DEFAULT_HP_WEIGHT_PLAYER;

        if (opponentAggressiveness > 0.7) {
            // Highly aggressive opponent -> increase our own HP priority (defend and survive)
            hpWeightBot = 3.5;
            hpWeightPlayer = 1.0;
        }
        if (opponentEnergyHoarding > 0.7) {
            // Opponent stacks energy on bench -> go ultra-aggressive to knock active down quickly
            prizeWeightBot = 250.0;
        }

        // C. Generate all possible actions
        List<GameActionRequest> actions = new ArrayList<>();

        // Action 1: Attack (always considered if satisfaction criteria met)
        CardInstance active = botPlayer.getActivePokemon();
        boolean canAttack = !(board.getTurnNumber() == 1 && board.getPlayer1().getPlayerId().equals(botPlayerId));
        if (active != null && canAttack) {
            for (Attack att : active.getTemplate().attacks()) {
                if (canSatisfyEnergyCost(active.getAttachedEnergies(), att.cost())) {
                    actions.add(new GameActionRequest("ATTACK", botPlayerId, null, null, att.name()));
                }
            }
        }

        // Action 2: Play Pokémon to Bench
        if (botPlayer.getBench().size() < 5) {
            for (CardInstance card : botPlayer.getHand()) {
                if (card.getTemplate().isBasicPokemon()) {
                    actions.add(new GameActionRequest("PLAY_POKEMON", botPlayerId, card.getInstanceId(), null, null));
                }
            }
        }

        // Action 3: Attach Energy
        if (!botPlayer.hasAttachedEnergyThisTurn()) {
            List<CardInstance> handEnergy = botPlayer.getHand().stream()
                    .filter(c -> c.getTemplate().isEnergy())
                    .collect(Collectors.toList());
            if (!handEnergy.isEmpty()) {
                CardInstance energy = handEnergy.get(0);
                if (active != null) {
                    actions.add(new GameActionRequest("ATTACH_ENERGY", botPlayerId, energy.getInstanceId(), active.getInstanceId(), null));
                }
                for (CardInstance b : botPlayer.getBench()) {
                    actions.add(new GameActionRequest("ATTACH_ENERGY", botPlayerId, energy.getInstanceId(), b.getInstanceId(), null));
                }
            }
        }

        // Action 4: Play Potion Trainer
        List<CardInstance> handPotions = botPlayer.getHand().stream()
                .filter(c -> c.getTemplate().isTrainer() && "Potion".equalsIgnoreCase(c.getTemplate().name()))
                .collect(Collectors.toList());
        if (!handPotions.isEmpty()) {
            CardInstance potion = handPotions.get(0);
            if (active != null && active.getDamageCounters() > 0) {
                actions.add(new GameActionRequest("PLAY_TRAINER", botPlayerId, potion.getInstanceId(), active.getInstanceId(), null));
            }
            for (CardInstance b : botPlayer.getBench()) {
                if (b.getDamageCounters() > 0) {
                    actions.add(new GameActionRequest("PLAY_TRAINER", botPlayerId, potion.getInstanceId(), b.getInstanceId(), null));
                }
            }
        }

        // Action 5: Retreat
        if (active != null && !botPlayer.getBench().isEmpty() && !botPlayer.hasRetreatedThisTurn()) {
            List<EnergyCost> retreatCost = active.getTemplate().retreatCost();
            int costVal = retreatCost != null ? retreatCost.stream().mapToInt(EnergyCost::amount).sum() : 0;
            if (active.getAttachedEnergies().size() >= costVal) {
                for (CardInstance b : botPlayer.getBench()) {
                    actions.add(new GameActionRequest("RETREAT", botPlayerId, active.getInstanceId(), b.getInstanceId(), null));
                }
            }
        }

        // Action 6: End Turn (always available)
        actions.add(new GameActionRequest("END_TURN", botPlayerId, null, null, null));

        // D. Evaluate Heuristic Score for each possible action
        List<ActionWithScore> scoredActions = new ArrayList<>();
        for (GameActionRequest req : actions) {
            double simulatedScore = evaluateActionScore(req, botPlayer, opponentPlayer, prizeWeightBot, prizeWeightPlayer, hpWeightBot, hpWeightPlayer);
            scoredActions.add(new ActionWithScore(req, simulatedScore));
        }

        // E. Sort and select top 3 actions
        scoredActions.sort((a, b) -> Double.compare(b.score, a.score));
        List<ActionWithScore> topActions = scoredActions.stream()
                .limit(3)
                .collect(Collectors.toList());

        // F. Softmax selection over the top options
        double temperature = 15.0; // controls randomness vs determination
        double sumExp = 0.0;
        for (ActionWithScore sa : topActions) {
            sumExp += Math.exp(sa.score / temperature);
        }

        double r = random.nextDouble();
        double runningSum = 0.0;
        GameActionRequest chosenRequest = topActions.get(0).request; // default to best

        for (ActionWithScore sa : topActions) {
            double prob = Math.exp(sa.score / temperature) / sumExp;
            runningSum += prob;
            if (r <= runningSum) {
                chosenRequest = sa.request;
                break;
            }
        }

        log.info("Bot Hard selected action: {} with score evaluation", chosenRequest.actionType());
        return chosenRequest;
    }

    /**
     * Evaluates a hypothetical score for an action to simulate future states.
     */
    private double evaluateActionScore(GameActionRequest req, PlayerState bot, PlayerState player,
                                       double prizeWeightBot, double prizeWeightPlayer, double hpWeightBot, double hpWeightPlayer) {
        double score = 0.0;

        // Base evaluation variables
        int botActiveHp = bot.getActivePokemon() != null ? bot.getActivePokemon().getRemainingHP() : 0;
        int playerActiveHp = player.getActivePokemon() != null ? player.getActivePokemon().getRemainingHP() : 0;
        int botBenchHp = bot.getBench().stream().mapToInt(CardInstance::getRemainingHP).sum();
        int playerBenchHp = player.getBench().stream().mapToInt(CardInstance::getRemainingHP).sum();
        int botPrizes = bot.getPrizeCards().size();
        int playerPrizes = player.getPrizeCards().size();
        int botEnergyCount = bot.getActivePokemon() != null ? bot.getActivePokemon().getAttachedEnergies().size() : 0;

        // Apply action effects dynamically to simulate resulting scores
        String type = req.actionType().toUpperCase();
        switch (type) {
            case "ATTACK" -> {
                CardInstance active = bot.getActivePokemon();
                if (active != null) {
                    Attack att = active.getTemplate().attacks().stream()
                            .filter(a -> a.name().equalsIgnoreCase(req.attackName()))
                            .findFirst()
                            .orElse(null);
                    if (att != null) {
                        int dmg = att.baseDamage();
                        playerActiveHp = Math.max(0, playerActiveHp - dmg);
                        if (playerActiveHp == 0) {
                            botPrizes = Math.max(0, botPrizes - 1); // taking prize card
                            score += 100.0; // KO bonus!
                        }
                        score += dmg * 1.5; // Damage dealt value
                    }
                }
            }
            case "PLAY_POKEMON" -> {
                score += 35.0; // Benched Pokemon utility
            }
            case "ATTACH_ENERGY" -> {
                score += 25.0; // Attached Energy utility
            }
            case "PLAY_TRAINER" -> {
                if ("Potion".equalsIgnoreCase(req.cardInstanceId())) {
                    score += 50.0; // Healed damage utility
                }
            }
            case "RETREAT" -> {
                // Retreating low HP active increases our survivability
                if (bot.getActivePokemon() != null && bot.getActivePokemon().getRemainingHP() < 40) {
                    score += 80.0;
                }
            }
            case "END_TURN" -> {
                score -= 10.0; // Slightly penalize passing without attacking
            }
        }

        // Apply Heuristic Scoring Function
        score += (6 - botPrizes) * prizeWeightBot;
        score -= (6 - playerPrizes) * prizeWeightPlayer;
        score += botActiveHp * hpWeightBot;
        score -= playerActiveHp * hpWeightPlayer;
        score += botBenchHp * (hpWeightBot * 0.5);
        score -= playerBenchHp * (hpWeightPlayer * 0.5);
        score += botEnergyCount * DEFAULT_ENERGY_WEIGHT_BOT;

        return score;
    }

    /**
     * Learning service executing asynchronously on match end.
     * Computes statistics from the log and updates BotMemory metrics in the DB.
     */
    @Async
    public void learnFromMatch(BoardState board, String humanPlayerId) {
        try {
            log.info("Starting persistent learning update for human player: {}", humanPlayerId);

            // Compute statistics based on the game logs
            List<String> logs = board.getLogs();
            if (logs == null || logs.isEmpty()) {
                return;
            }

            int totalActions = 0;
            int attackCount = 0;
            int retreatCount = 0;
            int healCount = 0;
            int energyCount = 0;

            String humanUsername = board.getPlayerState(humanPlayerId).getUsername();

            for (String logLine : logs) {
                if (logLine.contains(humanUsername)) {
                    totalActions++;
                    if (logLine.toLowerCase().contains("ataca") || logLine.toLowerCase().contains("attack")) {
                        attackCount++;
                    }
                    if (logLine.toLowerCase().contains("retira") || logLine.toLowerCase().contains("retreat")) {
                        retreatCount++;
                    }
                    if (logLine.toLowerCase().contains("pocion") || logLine.toLowerCase().contains("potion") || logLine.toLowerCase().contains("healed")) {
                        healCount++;
                    }
                    if (logLine.toLowerCase().contains("une energia") || logLine.toLowerCase().contains("attached energy")) {
                        energyCount++;
                    }
                }
            }

            if (totalActions == 0) return;

            // Calculate ratios normalled between 0.0 and 1.0
            double matchAggressiveness = (double) attackCount / totalActions;
            double matchRetreatRate = (double) retreatCount / Math.max(1, totalActions);
            double matchHealingFreq = (double) healCount / Math.max(1, totalActions);
            double matchEnergyHoarding = (double) energyCount / Math.max(1, totalActions);

            // Exponential Moving Average Update ratio alpha = 0.25
            updateMetric(humanPlayerId, "AGGRESSIVENESS_INDEX", matchAggressiveness);
            updateMetric(humanPlayerId, "RETREAT_RATE", matchRetreatRate);
            updateMetric(humanPlayerId, "HEALING_FREQUENCY", matchHealingFreq);
            updateMetric(humanPlayerId, "ENERGY_HOARDING_TENDENCY", matchEnergyHoarding);

            log.info("Learning sequence completed successfully. Bot memory updated for user ID: {}", humanPlayerId);

        } catch (Exception e) {
            log.error("Error occurred during async bot learning sequence", e);
        }
    }

    private void updateMetric(String userId, String metricName, double matchValue) {
        BotMemory memory = botMemoryRepository.findByUserIdAndMetricName(userId, metricName)
                .orElseGet(() -> new BotMemory(UUID.randomUUID().toString(), userId, metricName, 0.5));

        double oldVal = memory.getMetricValue();
        double alpha = 0.25;
        double newVal = ((1 - alpha) * oldVal) + (alpha * matchValue);

        memory.setMetricValue(Math.max(0.0, Math.min(1.0, newVal)));
        memory.setLastUpdated(java.time.LocalDateTime.now());
        botMemoryRepository.save(memory);
    }

    private double getMetricValue(List<BotMemory> memories, String metricName, double defaultValue) {
        return memories.stream()
                .filter(m -> m.getMetricName().equalsIgnoreCase(metricName))
                .map(BotMemory::getMetricValue)
                .findFirst()
                .orElse(defaultValue);
    }

    private boolean canSatisfyEnergyCost(List<CardInstance> attached, List<EnergyCost> cost) {
        if (cost == null || cost.isEmpty()) {
            return true;
        }

        Map<EnergyType, Integer> attachedCount = new HashMap<>();
        for (CardInstance energyCard : attached) {
            List<EnergyType> types = energyCard.getTemplate().types();
            if (types != null && !types.isEmpty()) {
                EnergyType type = types.get(0);
                attachedCount.put(type, attachedCount.getOrDefault(type, 0) + 1);
            }
        }

        Map<EnergyType, Integer> requiredCount = new HashMap<>();
        int requiredColorless = 0;

        for (EnergyCost req : cost) {
            if (req.type() == EnergyType.COLORLESS) {
                requiredColorless += req.amount();
            } else {
                requiredCount.put(req.type(), requiredCount.getOrDefault(req.type(), 0) + req.amount());
            }
        }

        for (Map.Entry<EnergyType, Integer> entry : requiredCount.entrySet()) {
            EnergyType type = entry.getKey();
            int required = entry.getValue();
            int possessed = attachedCount.getOrDefault(type, 0);
            if (possessed < required) {
                return false;
            }
            attachedCount.put(type, possessed - required);
        }

        int totalRemaining = attachedCount.values().stream().mapToInt(Integer::intValue).sum();
        return totalRemaining >= requiredColorless;
    }

    private boolean satisfiesAllAttacksCost(CardInstance pokemon) {
        List<Attack> attacks = pokemon.getTemplate().attacks();
        if (attacks == null || attacks.isEmpty()) return true;
        for (Attack a : attacks) {
            if (!canSatisfyEnergyCost(pokemon.getAttachedEnergies(), a.cost())) {
                return false;
            }
        }
        return true;
    }

    private static class ActionWithScore {
        final GameActionRequest request;
        final double score;

        ActionWithScore(GameActionRequest request, double score) {
            this.request = request;
            this.score = score;
        }
    }
}
