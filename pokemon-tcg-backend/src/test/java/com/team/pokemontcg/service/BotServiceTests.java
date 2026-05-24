package com.team.pokemontcg.service;

import com.team.pokemontcg.dto.GameActionRequest;
import com.team.pokemontcg.engine.model.*;
import com.team.pokemontcg.entity.BotMemory;
import com.team.pokemontcg.repository.BotMemoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;


import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BotServiceTests {

    private BotMemoryRepository botMemoryRepository;
    private BotService botService;

    // Card templates for tests
    private CardTemplate pikachuTemplate;
    private CardTemplate raichuTemplate;
    private CardTemplate weedleTemplate;
    private CardTemplate energyTemplate;
    private CardTemplate potionTemplate;

    @BeforeEach
    void setUp() {
        botMemoryRepository = mock(BotMemoryRepository.class);
        botService = new BotService(botMemoryRepository);

        // Pikachu: Basic Pokémon, 60 HP, 1 Lightning Energy required for attack
        pikachuTemplate = new CardTemplate(
                "xy1-42", "Pikachu", CardType.POKEMON, List.of("Basic"),
                60, List.of(EnergyType.LIGHTNING), EnergyType.FIGHTING, 2,
                EnergyType.METAL, -20, List.of(new EnergyCost(EnergyType.COLORLESS, 1)),
                List.of(Attack.of("Thunderbolt", List.of(new EnergyCost(EnergyType.LIGHTNING, 1)), 30, "Zap", "")),
                null, "image.png"
        );

        // Weedle: Basic Pokémon, 40 HP
        weedleTemplate = new CardTemplate(
                "xy1-5", "Weedle", CardType.POKEMON, List.of("Basic"),
                40, List.of(EnergyType.GRASS), null, 0, null, 0, null,
                List.of(Attack.of("Sting", Collections.emptyList(), 10, "Sting", "")),
                null, "image.png"
        );

        // Raichu: Stage 1 Pokémon, 90 HP
        raichuTemplate = new CardTemplate(
                "xy1-43", "Raichu", CardType.POKEMON, List.of("Stage 1", "Evolves from Pikachu"),
                90, List.of(EnergyType.LIGHTNING), null, 0, null, 0, null,
                List.of(Attack.of("Thunder", List.of(new EnergyCost(EnergyType.LIGHTNING, 2)), 80, "Heavy", "")),
                null, "image.png"
        );

        // Energy: Lightning Energy
        energyTemplate = new CardTemplate(
                "xy1-energy-lightning", "Lightning Energy", CardType.ENERGY, List.of("Basic"),
                0, List.of(EnergyType.LIGHTNING), null, 0, null, 0, null, null, null, "lightning.png"
        );

        // Potion: Trainer Item card
        potionTemplate = new CardTemplate(
                "xy1-trainer-potion", "Potion", CardType.TRAINER, List.of("Item"),
                0, null, null, 0, null, 0, null, null, "POTION", "potion.png"
        );
    }

    @Test
    void testComputeNextAction_NullPlayers() {
        PlayerState p1 = new PlayerState("bot-1", "BotPlayer");
        PlayerState p2 = new PlayerState("player-1", "HumanPlayer");
        BoardState board = new BoardState("match-1", p1, p2);
        assertNull(botService.computeNextAction(board, "unknown-player", "EASY"));
    }

    @Test
    void testComputeNextAction_Setup_NoBasics_Mulligan() {
        PlayerState p1 = new PlayerState("bot-1", "BotPlayer");
        PlayerState p2 = new PlayerState("player-1", "HumanPlayer");
        BoardState board = new BoardState("match-1", p1, p2);
        board.setStatus(GameStatus.SETUP);

        // Bot hand has only Stage 1 / Energy / Trainer (No Basics)
        p1.getHand().add(new CardInstance("raichu-1", raichuTemplate));
        p1.getHand().add(new CardInstance("energy-1", energyTemplate));

        GameActionRequest action = botService.computeNextAction(board, "bot-1", "EASY");
        assertNotNull(action);
        assertEquals("DECLARE_MULLIGAN", action.actionType());
        assertEquals("bot-1", action.playerId());
    }

    @Test
    void testComputeNextAction_Setup_HasBasics_SelectActive_Easy() {
        PlayerState p1 = new PlayerState("bot-1", "BotPlayer");
        PlayerState p2 = new PlayerState("player-1", "HumanPlayer");
        BoardState board = new BoardState("match-1", p1, p2);
        board.setStatus(GameStatus.SETUP);

        // Bot hand has Weedle (40HP) first, then Pikachu (60HP)
        CardInstance weedle = new CardInstance("weedle-1", weedleTemplate);
        CardInstance pikachu = new CardInstance("pikachu-1", pikachuTemplate);
        p1.getHand().add(weedle);
        p1.getHand().add(pikachu);

        // EASY: picks first available basic (weedle-1)
        GameActionRequest action = botService.computeNextAction(board, "bot-1", "EASY");
        assertNotNull(action);
        assertEquals("SELECT_ACTIVE", action.actionType());
        assertEquals("weedle-1", action.cardInstanceId());
    }

    @Test
    void testComputeNextAction_Setup_HasBasics_SelectActive_MediumOrHard() {
        PlayerState p1 = new PlayerState("bot-1", "BotPlayer");
        PlayerState p2 = new PlayerState("player-1", "HumanPlayer");
        BoardState board = new BoardState("match-1", p1, p2);
        board.setStatus(GameStatus.SETUP);

        // Bot hand has Weedle (40HP) first, then Pikachu (60HP)
        CardInstance weedle = new CardInstance("weedle-1", weedleTemplate);
        CardInstance pikachu = new CardInstance("pikachu-1", pikachuTemplate);
        p1.getHand().add(weedle);
        p1.getHand().add(pikachu);

        // MEDIUM/HARD: picks basic with highest HP (pikachu-1)
        GameActionRequest action = botService.computeNextAction(board, "bot-1", "MEDIUM");
        assertNotNull(action);
        assertEquals("SELECT_ACTIVE", action.actionType());
        assertEquals("pikachu-1", action.cardInstanceId());
    }

    @Test
    void testComputeNextAction_Setup_MulliganDrawCard() {
        PlayerState p1 = new PlayerState("bot-1", "BotPlayer");
        PlayerState p2 = new PlayerState("player-1", "HumanPlayer");
        BoardState board = new BoardState("match-1", p1, p2);
        board.setStatus(GameStatus.SETUP);

        // Active already selected for bot
        p1.setActivePokemon(new CardInstance("pikachu-1", pikachuTemplate));

        // Opponent has more mulligans
        p2.incrementMulliganCount(); // 1

        GameActionRequest action = botService.computeNextAction(board, "bot-1", "EASY");
        assertNotNull(action);
        assertEquals("DRAW_MULLIGAN_CARD", action.actionType());
    }

    @Test
    void testComputeNextAction_Active_KOReplacement_Easy() {
        PlayerState p1 = new PlayerState("bot-1", "BotPlayer");
        PlayerState p2 = new PlayerState("player-1", "HumanPlayer");
        BoardState board = new BoardState("match-1", p1, p2);
        board.setStatus(GameStatus.ACTIVE);

        // Bot active is KO'd (null), but bench has two pokémon
        p1.setActivePokemon(null);
        CardInstance weedle = new CardInstance("weedle-1", weedleTemplate);
        CardInstance pikachu = new CardInstance("pikachu-1", pikachuTemplate);
        p1.getBench().add(weedle);
        p1.getBench().add(pikachu);

        // EASY: replaces with first bench card (weedle-1)
        GameActionRequest action = botService.computeNextAction(board, "bot-1", "EASY");
        assertNotNull(action);
        assertEquals("SELECT_ACTIVE", action.actionType());
        assertEquals("weedle-1", action.cardInstanceId());
    }

    @Test
    void testComputeNextAction_Active_KOReplacement_MediumOrHard() {
        PlayerState p1 = new PlayerState("bot-1", "BotPlayer");
        PlayerState p2 = new PlayerState("player-1", "HumanPlayer");
        BoardState board = new BoardState("match-1", p1, p2);
        board.setStatus(GameStatus.ACTIVE);

        // Bot active is KO'd (null), but bench has Weedle (40HP) and Pikachu (60HP)
        p1.setActivePokemon(null);
        CardInstance weedle = new CardInstance("weedle-1", weedleTemplate);
        CardInstance pikachu = new CardInstance("pikachu-1", pikachuTemplate);
        p1.getBench().add(weedle);
        p1.getBench().add(pikachu);

        // MEDIUM/HARD: selects highest remaining HP (pikachu-1)
        GameActionRequest action = botService.computeNextAction(board, "bot-1", "HARD");
        assertNotNull(action);
        assertEquals("SELECT_ACTIVE", action.actionType());
        assertEquals("pikachu-1", action.cardInstanceId());
    }

    @Test
    void testComputeNextAction_NotBotsTurn() {
        PlayerState p1 = new PlayerState("bot-1", "BotPlayer");
        PlayerState p2 = new PlayerState("player-1", "HumanPlayer");
        BoardState board = new BoardState("match-1", p1, p2);
        board.setStatus(GameStatus.ACTIVE);
        board.setCurrentTurnOwnerId("player-1"); // Opponent's turn

        GameActionRequest action = botService.computeNextAction(board, "bot-1", "EASY");
        assertNull(action);
    }

    @Test
    void testComputeEasyAction_Attack() {
        PlayerState p1 = new PlayerState("bot-1", "BotPlayer");
        PlayerState p2 = new PlayerState("player-1", "HumanPlayer");
        BoardState board = new BoardState("match-1", p1, p2);
        board.setStatus(GameStatus.ACTIVE);
        board.setCurrentTurnOwnerId("bot-1");
        board.setTurnNumber(2); // Turn > 1, so attacks allowed

        CardInstance active = new CardInstance("pikachu-1", pikachuTemplate);
        p1.setActivePokemon(active);

        // Attach 1 Lightning energy to satisfy "Thunderbolt" (requires 1 Lightning)
        CardInstance energy = new CardInstance("energy-1", energyTemplate);
        active.attachEnergy(energy);

        GameActionRequest action = botService.computeNextAction(board, "bot-1", "EASY");
        assertNotNull(action);
        assertEquals("ATTACK", action.actionType());
        assertEquals("Thunderbolt", action.attackName());
    }

    @Test
    void testComputeEasyAction_PlayPokemonBench() {
        PlayerState p1 = new PlayerState("bot-1", "BotPlayer");
        PlayerState p2 = new PlayerState("player-1", "HumanPlayer");
        BoardState board = new BoardState("match-1", p1, p2);
        board.setStatus(GameStatus.ACTIVE);
        board.setCurrentTurnOwnerId("bot-1");
        board.setTurnNumber(1); // Turn 1 (first player cannot attack)

        CardInstance active = new CardInstance("pikachu-1", pikachuTemplate);
        p1.setActivePokemon(active);

        // Hand has Weedle
        p1.getHand().add(new CardInstance("weedle-1", weedleTemplate));

        // Let's compute. Since attack is disallowed on turn 1, bot will play pokemon/attach energy
        GameActionRequest action = botService.computeNextAction(board, "bot-1", "EASY");
        assertNotNull(action);
        // Can be PLAY_POKEMON, ATTACH_ENERGY, or END_TURN due to random.
        // Let's just assert that it is computed and isn't null.
        assertTrue(List.of("PLAY_POKEMON", "ATTACH_ENERGY", "END_TURN").contains(action.actionType()));
    }

    @Test
    void testComputeMediumAction_PlayPokemonBench() {
        PlayerState p1 = new PlayerState("bot-1", "BotPlayer");
        PlayerState p2 = new PlayerState("player-1", "HumanPlayer");
        BoardState board = new BoardState("match-1", p1, p2);
        board.setStatus(GameStatus.ACTIVE);
        board.setCurrentTurnOwnerId("bot-1");

        CardInstance active = new CardInstance("pikachu-1", pikachuTemplate);
        p1.setActivePokemon(active);

        // Hand has Weedle
        p1.getHand().add(new CardInstance("weedle-1", weedleTemplate));

        // Priority 1 for Medium is playing basic Pokémon to bench
        GameActionRequest action = botService.computeNextAction(board, "bot-1", "MEDIUM");
        assertNotNull(action);
        assertEquals("PLAY_POKEMON", action.actionType());
        assertEquals("weedle-1", action.cardInstanceId());
    }

    @Test
    void testComputeMediumAction_PlayPotion() {
        PlayerState p1 = new PlayerState("bot-1", "BotPlayer");
        PlayerState p2 = new PlayerState("player-1", "HumanPlayer");
        BoardState board = new BoardState("match-1", p1, p2);
        board.setStatus(GameStatus.ACTIVE);
        board.setCurrentTurnOwnerId("bot-1");

        CardInstance active = new CardInstance("pikachu-1", pikachuTemplate);
        active.setDamageCounters(3); // Damaged (30 damage)
        p1.setActivePokemon(active);

        // Hand has Potion Trainer
        p1.getHand().add(new CardInstance("potion-1", potionTemplate));

        // Priority 2 for Medium (if no basic in hand to bench) is healing
        GameActionRequest action = botService.computeNextAction(board, "bot-1", "MEDIUM");
        assertNotNull(action);
        assertEquals("PLAY_TRAINER", action.actionType());
        assertEquals("potion-1", action.cardInstanceId());
        assertEquals("pikachu-1", action.targetInstanceId());
    }

    @Test
    void testComputeMediumAction_Retreat() {
        PlayerState p1 = new PlayerState("bot-1", "BotPlayer");
        PlayerState p2 = new PlayerState("player-1", "HumanPlayer");
        BoardState board = new BoardState("match-1", p1, p2);
        board.setStatus(GameStatus.ACTIVE);
        board.setCurrentTurnOwnerId("bot-1");

        CardInstance active = new CardInstance("pikachu-1", pikachuTemplate);
        active.setDamageCounters(5); // 50 damage -> Remaining HP: 10/60 (less than 30%)
        p1.setActivePokemon(active);

        // Pikachu retreat cost is 1 colorless energy. Attach 1 lightning energy
        active.attachEnergy(new CardInstance("energy-1", energyTemplate));

        // Bench has healthy Weedle (40HP, 100%)
        CardInstance backup = new CardInstance("weedle-1", weedleTemplate);
        p1.getBench().add(backup);

        // Priority 3 (if no healing/benching in hand) is retreating low HP Active
        GameActionRequest action = botService.computeNextAction(board, "bot-1", "MEDIUM");
        assertNotNull(action);
        assertEquals("RETREAT", action.actionType());
        assertEquals("pikachu-1", action.cardInstanceId());
        assertEquals("weedle-1", action.targetInstanceId());
    }

    @Test
    void testComputeMediumAction_AttachEnergy() {
        PlayerState p1 = new PlayerState("bot-1", "BotPlayer");
        PlayerState p2 = new PlayerState("player-1", "HumanPlayer");
        BoardState board = new BoardState("match-1", p1, p2);
        board.setStatus(GameStatus.ACTIVE);
        board.setCurrentTurnOwnerId("bot-1");

        CardInstance active = new CardInstance("pikachu-1", pikachuTemplate);
        p1.setActivePokemon(active);

        // Hand has Lightning energy
        p1.getHand().add(new CardInstance("energy-1", energyTemplate));

        // Priority 4 (if no benching, healing, or retreating) is attaching energy
        GameActionRequest action = botService.computeNextAction(board, "bot-1", "MEDIUM");
        assertNotNull(action);
        assertEquals("ATTACH_ENERGY", action.actionType());
        assertEquals("energy-1", action.cardInstanceId());
        assertEquals("pikachu-1", action.targetInstanceId());
    }

    @Test
    void testComputeMediumAction_AttackHighestDamage() {
        PlayerState p1 = new PlayerState("bot-1", "BotPlayer");
        PlayerState p2 = new PlayerState("player-1", "HumanPlayer");
        BoardState board = new BoardState("match-1", p1, p2);
        board.setStatus(GameStatus.ACTIVE);
        board.setCurrentTurnOwnerId("bot-1");
        board.setTurnNumber(2);

        CardInstance active = new CardInstance("pikachu-1", pikachuTemplate);
        p1.setActivePokemon(active);

        // Attach energy to satisfy Thunderbolt attack
        active.attachEnergy(new CardInstance("energy-1", energyTemplate));

        // Priority 5 is attacking
        GameActionRequest action = botService.computeNextAction(board, "bot-1", "MEDIUM");
        assertNotNull(action);
        assertEquals("ATTACK", action.actionType());
        assertEquals("Thunderbolt", action.attackName());
    }

    @Test
    void testComputeHardAction_AggressiveOpponentMode() {
        PlayerState p1 = new PlayerState("bot-1", "BotPlayer");
        PlayerState p2 = new PlayerState("player-1", "HumanPlayer");
        BoardState board = new BoardState("match-1", p1, p2);
        board.setStatus(GameStatus.ACTIVE);
        board.setCurrentTurnOwnerId("bot-1");
        board.setTurnNumber(2);

        CardInstance active = new CardInstance("pikachu-1", pikachuTemplate);
        p1.setActivePokemon(active);

        // Mock opponent is highly aggressive
        BotMemory aggressiveMemory = new BotMemory("mem-1", "player-1", "AGGRESSIVENESS_INDEX", 0.9);
        when(botMemoryRepository.findByUserId("player-1")).thenReturn(List.of(aggressiveMemory));

        // Compute action under HARD difficulty
        GameActionRequest action = botService.computeNextAction(board, "bot-1", "HARD");
        assertNotNull(action);
    }

    @Test
    void testComputeHardAction_EnergyHoardingOpponentMode() {
        PlayerState p1 = new PlayerState("bot-1", "BotPlayer");
        PlayerState p2 = new PlayerState("player-1", "HumanPlayer");
        BoardState board = new BoardState("match-1", p1, p2);
        board.setStatus(GameStatus.ACTIVE);
        board.setCurrentTurnOwnerId("bot-1");
        board.setTurnNumber(2);

        CardInstance active = new CardInstance("pikachu-1", pikachuTemplate);
        p1.setActivePokemon(active);

        // Mock opponent is energy hoarding
        BotMemory hoardingMemory = new BotMemory("mem-1", "player-1", "ENERGY_HOARDING_TENDENCY", 0.85);
        when(botMemoryRepository.findByUserId("player-1")).thenReturn(List.of(hoardingMemory));

        // Compute action under HARD difficulty
        GameActionRequest action = botService.computeNextAction(board, "bot-1", "HARD");
        assertNotNull(action);
    }

    @Test
    void testComputeHardAction_FullOptionScoringAndSimulation() {
        PlayerState p1 = new PlayerState("bot-1", "BotPlayer");
        PlayerState p2 = new PlayerState("player-1", "HumanPlayer");
        BoardState board = new BoardState("match-1", p1, p2);
        board.setStatus(GameStatus.ACTIVE);
        board.setCurrentTurnOwnerId("bot-1");
        board.setTurnNumber(2);

        CardInstance active = new CardInstance("pikachu-1", pikachuTemplate);
        active.setDamageCounters(5); // low HP
        p1.setActivePokemon(active);
        active.attachEnergy(new CardInstance("energy-1", energyTemplate));

        CardInstance benchPika = new CardInstance("pikachu-bench", pikachuTemplate);
        p1.getBench().add(benchPika);

        p2.setActivePokemon(new CardInstance("weedle-opponent", weedleTemplate));

        // Hand options to stimulate evaluateActionScore for all types:
        // 1. Play Pokémon
        p1.getHand().add(new CardInstance("weedle-hand", weedleTemplate));
        // 2. Play Trainer Potion
        p1.getHand().add(new CardInstance("potion-hand", potionTemplate));
        // 3. Attach Energy
        p1.getHand().add(new CardInstance("energy-hand", energyTemplate));

        // Mock empty memory for standard defaults
        when(botMemoryRepository.findByUserId("player-1")).thenReturn(Collections.emptyList());

        // Compute HARD action (which runs the simulation logic of evaluateActionScore for all action branches)
        GameActionRequest action = botService.computeNextAction(board, "bot-1", "HARD");
        assertNotNull(action);
        assertTrue(List.of("ATTACK", "PLAY_POKEMON", "ATTACH_ENERGY", "PLAY_TRAINER", "RETREAT", "END_TURN").contains(action.actionType()));
    }

    @Test
    void testLearnFromMatch_EmptyLogs() {
        PlayerState p1 = new PlayerState("bot-1", "BotPlayer");
        PlayerState p2 = new PlayerState("player-1", "HumanPlayer");
        BoardState board = new BoardState("match-1", p1, p2);
        board.getLogs().clear();

        // Act & Assert (Should not throw and return early)
        assertDoesNotThrow(() -> botService.learnFromMatch(board, "player-1"));
        verify(botMemoryRepository, never()).save(any(BotMemory.class));
    }

    @Test
    void testLearnFromMatch_WithLogs_UpdatesMemory() {
        PlayerState p1 = new PlayerState("bot-1", "BotPlayer");
        PlayerState p2 = new PlayerState("player-1", "HumanAlice");
        BoardState board = new BoardState("match-1", p1, p2);

        // Build log lines matching the human player actions
        List<String> logs = new ArrayList<>();
        logs.add("HumanAlice ataca con Thunderbolt");
        logs.add("HumanAlice retira a su Pokemon");
        logs.add("HumanAlice usa pocion en Pikachu");
        logs.add("HumanAlice une energia Lightning a Pikachu");
        board.getLogs().addAll(logs);

        // Mock repository lookup to return empty first, then verify save
        when(botMemoryRepository.findByUserIdAndMetricName("player-1", "AGGRESSIVENESS_INDEX"))
                .thenReturn(Optional.empty());
        when(botMemoryRepository.findByUserIdAndMetricName("player-1", "RETREAT_RATE"))
                .thenReturn(Optional.of(new BotMemory("mem-2", "player-1", "RETREAT_RATE", 0.5)));
        when(botMemoryRepository.findByUserIdAndMetricName("player-1", "HEALING_FREQUENCY"))
                .thenReturn(Optional.empty());
        when(botMemoryRepository.findByUserIdAndMetricName("player-1", "ENERGY_HOARDING_TENDENCY"))
                .thenReturn(Optional.empty());

        botService.learnFromMatch(board, "player-1");

        // Verify that botMemoryRepository save was called for the 4 metrics
        verify(botMemoryRepository, times(4)).save(any(BotMemory.class));
    }
}
