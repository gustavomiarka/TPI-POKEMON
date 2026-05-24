package com.team.pokemontcg.engine;

import com.team.pokemontcg.engine.exception.InvalidMoveException;
import com.team.pokemontcg.engine.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DetailedEngineTests {

    private RuleValidator validator;
    private DamageCalculator damageCalculator;
    private StatusEffectManager statusManager;
    private MockCoinService coinService;

    // Base Templates
    private CardTemplate pikachuTemplate;
    private CardTemplate raichuTemplate;
    private CardTemplate energyTemplateGrass;
    private CardTemplate energyTemplateFire;
    private CardTemplate potionTemplate;
    private CardTemplate supporterTemplate;
    private CardTemplate stadiumTemplate;

    @BeforeEach
    void setUp() {
        validator = new RuleValidator();
        damageCalculator = new DamageCalculator();
        coinService = new MockCoinService();
        statusManager = new StatusEffectManager(coinService);

        // Pikachu (Basic Pokémon)
        pikachuTemplate = new CardTemplate(
                "xy1-1", "Pikachu", CardType.POKEMON, List.of("Basic"),
                60, List.of(EnergyType.LIGHTNING), EnergyType.FIGHTING, 2,
                EnergyType.METAL, -20, List.of(new EnergyCost(EnergyType.COLORLESS, 1)),
                List.of(Attack.of("Thunder Shock", List.of(new EnergyCost(EnergyType.LIGHTNING, 1)), 20, "Paraliza", "APPLY_PARALYSIS")),
                null, ""
        );

        // Raichu (Stage 1 Pokémon, Evolves from Pikachu)
        raichuTemplate = new CardTemplate(
                "xy1-2", "Raichu", CardType.POKEMON, List.of("Stage 1", "Evolves from Pikachu"),
                90, List.of(EnergyType.LIGHTNING), EnergyType.FIGHTING, 2,
                EnergyType.METAL, -20, List.of(new EnergyCost(EnergyType.COLORLESS, 2)),
                List.of(Attack.of("Thunderbolt", List.of(new EnergyCost(EnergyType.LIGHTNING, 2)), 60, "Heavy damage", "")),
                null, ""
        );

        // Energy Templates
        energyTemplateGrass = new CardTemplate(
                "xy1-100", "Grass Energy", CardType.ENERGY, List.of("Basic"),
                0, List.of(EnergyType.GRASS), null, 0, null, 0, null, null, null, ""
        );

        energyTemplateFire = new CardTemplate(
                "xy1-101", "Fire Energy", CardType.ENERGY, List.of("Basic"),
                0, List.of(EnergyType.FIRE), null, 0, null, 0, null, null, null, ""
        );

        // Trainer - Item (Potion)
        potionTemplate = new CardTemplate(
                "xy1-102", "Potion", CardType.TRAINER, List.of("Item"),
                0, null, null, 0, null, 0, null, null, "POTION", ""
        );

        // Trainer - Supporter
        supporterTemplate = new CardTemplate(
                "xy1-103", "Professor Sycamore", CardType.TRAINER, List.of("Supporter"),
                0, null, null, 0, null, 0, null, null, "SYCAMORE", ""
        );

        // Trainer - Stadium
        stadiumTemplate = new CardTemplate(
                "xy1-104", "Forest of Giant Plants", CardType.TRAINER, List.of("Stadium"),
                0, null, null, 0, null, 0, null, null, "FOREST", ""
        );
    }

    // ==========================================
    // RULE VALIDATOR TESTS
    // ==========================================

    @Test
    void testPlayPokemon_CardNotInHand() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance card = new CardInstance("pika-1", pikachuTemplate);

        // Card not added to hand
        assertThrows(InvalidMoveException.class, () -> validator.validatePlayPokemon(player, card));
    }

    @Test
    void testPlayPokemon_NotBasicPokemon() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance raichu = new CardInstance("raichu-1", raichuTemplate);
        player.getHand().add(raichu);

        // Raichu is Stage 1, not Basic
        assertThrows(InvalidMoveException.class, () -> validator.validatePlayPokemon(player, raichu));
    }

    @Test
    void testPlayPokemon_BenchFull() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance cardToPlay = new CardInstance("pika-play", pikachuTemplate);
        player.getHand().add(cardToPlay);

        // Fill bench with 5 Pokémon
        for (int i = 0; i < 5; i++) {
            player.getBench().add(new CardInstance("bench-" + i, pikachuTemplate));
        }

        assertThrows(InvalidMoveException.class, () -> validator.validatePlayPokemon(player, cardToPlay));
    }

    @Test
    void testPlayPokemon_Success() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance card = new CardInstance("pika-1", pikachuTemplate);
        player.getHand().add(card);

        assertDoesNotThrow(() -> validator.validatePlayPokemon(player, card));
    }

    @Test
    void testEvolvePokemon_TurnOneRestriction() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance basic = new CardInstance("pika-1", pikachuTemplate);
        CardInstance evolution = new CardInstance("raichu-1", raichuTemplate);

        assertThrows(InvalidMoveException.class, () -> validator.validateEvolvePokemon(player, basic, evolution, 1));
    }

    @Test
    void testEvolvePokemon_EvolutionNotInHand() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance basic = new CardInstance("pika-1", pikachuTemplate);
        CardInstance evolution = new CardInstance("raichu-1", raichuTemplate);
        
        // Evolution raichu is not in hand
        assertThrows(InvalidMoveException.class, () -> validator.validateEvolvePokemon(player, basic, evolution, 2));
    }

    @Test
    void testEvolvePokemon_NotAnEvolutionCard() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance basic = new CardInstance("pika-1", pikachuTemplate);
        CardInstance anotherBasic = new CardInstance("pika-hand", pikachuTemplate);
        player.getHand().add(anotherBasic);

        // Playing a Basic card as evolution
        assertThrows(InvalidMoveException.class, () -> validator.validateEvolvePokemon(player, basic, anotherBasic, 2));
    }

    @Test
    void testEvolvePokemon_BasicPokemonNotInPlay() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance basic = new CardInstance("pika-1", pikachuTemplate);
        CardInstance evolution = new CardInstance("raichu-1", raichuTemplate);
        player.getHand().add(evolution);

        // basic is not active and not in bench
        assertThrows(InvalidMoveException.class, () -> validator.validateEvolvePokemon(player, basic, evolution, 2));
    }

    @Test
    void testEvolvePokemon_EnteredPlayThisTurn() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance basic = new CardInstance("pika-1", pikachuTemplate);
        basic.setEnteredPlayTurn(2);
        player.setActivePokemon(basic);

        CardInstance evolution = new CardInstance("raichu-1", raichuTemplate);
        player.getHand().add(evolution);

        // Evolving in turn 2 when basic entered play in turn 2
        assertThrows(InvalidMoveException.class, () -> validator.validateEvolvePokemon(player, basic, evolution, 2));
    }

    @Test
    void testEvolvePokemon_EvolutionRelationshipMismatch() {
        PlayerState player = new PlayerState("player-1", "Alice");
        
        // Basic is Charmander
        CardTemplate charmanderTemplate = new CardTemplate(
                "xy1-3", "Charmander", CardType.POKEMON, List.of("Basic"),
                50, List.of(EnergyType.FIRE), null, 0, null, 0, null, null, null, ""
        );
        CardInstance basic = new CardInstance("char-1", charmanderTemplate);
        basic.setEnteredPlayTurn(1);
        player.setActivePokemon(basic);

        // Evolution is Raichu (evolves from Pikachu, not Charmander)
        CardInstance evolution = new CardInstance("raichu-1", raichuTemplate);
        player.getHand().add(evolution);

        assertThrows(InvalidMoveException.class, () -> validator.validateEvolvePokemon(player, basic, evolution, 2));
    }

    @Test
    void testEvolvePokemon_Success() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance basic = new CardInstance("pika-1", pikachuTemplate);
        basic.setEnteredPlayTurn(1);
        player.setActivePokemon(basic);

        CardInstance evolution = new CardInstance("raichu-1", raichuTemplate);
        player.getHand().add(evolution);

        assertDoesNotThrow(() -> validator.validateEvolvePokemon(player, basic, evolution, 2));
    }

    @Test
    void testAttachEnergy_NotInHand() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance energy = new CardInstance("energy-1", energyTemplateGrass);
        CardInstance target = new CardInstance("pika-1", pikachuTemplate);

        assertThrows(InvalidMoveException.class, () -> validator.validateAttachEnergy(player, energy, target));
    }

    @Test
    void testAttachEnergy_NotAnEnergyCard() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance nonEnergy = new CardInstance("potion-hand", potionTemplate);
        CardInstance target = new CardInstance("pika-1", pikachuTemplate);
        player.getHand().add(nonEnergy);

        assertThrows(InvalidMoveException.class, () -> validator.validateAttachEnergy(player, nonEnergy, target));
    }

    @Test
    void testAttachEnergy_TargetNotInPlay() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance energy = new CardInstance("energy-1", energyTemplateGrass);
        CardInstance target = new CardInstance("pika-1", pikachuTemplate);
        player.getHand().add(energy);

        // target not in active/bench
        assertThrows(InvalidMoveException.class, () -> validator.validateAttachEnergy(player, energy, target));
    }

    @Test
    void testAttachEnergy_AlreadyAttachedThisTurn() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance energy = new CardInstance("energy-1", energyTemplateGrass);
        CardInstance target = new CardInstance("pika-1", pikachuTemplate);
        player.getHand().add(energy);
        player.setActivePokemon(target);

        // Simulate energy already attached
        player.setAttachedEnergyThisTurn(true);

        assertThrows(InvalidMoveException.class, () -> validator.validateAttachEnergy(player, energy, target));
    }

    @Test
    void testAttachEnergy_Success() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance energy = new CardInstance("energy-1", energyTemplateGrass);
        CardInstance target = new CardInstance("pika-1", pikachuTemplate);
        player.getHand().add(energy);
        player.setActivePokemon(target);

        assertDoesNotThrow(() -> validator.validateAttachEnergy(player, energy, target));
    }

    @Test
    void testPlayTrainer_NotInHand() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance trainer = new CardInstance("potion-1", potionTemplate);

        assertThrows(InvalidMoveException.class, () -> validator.validatePlayTrainer(player, trainer));
    }

    @Test
    void testPlayTrainer_NotATrainerCard() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance pokemonInHand = new CardInstance("pika-hand", pikachuTemplate);
        player.getHand().add(pokemonInHand);

        assertThrows(InvalidMoveException.class, () -> validator.validatePlayTrainer(player, pokemonInHand));
    }

    @Test
    void testPlayTrainer_MultipleSupportersThisTurn() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance supporter = new CardInstance("supporter-1", supporterTemplate);
        player.getHand().add(supporter);

        player.setPlayedSupporterThisTurn(true);

        assertThrows(InvalidMoveException.class, () -> validator.validatePlayTrainer(player, supporter));
    }

    @Test
    void testPlayTrainer_MultipleStadiumsThisTurn() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance stadium = new CardInstance("stadium-1", stadiumTemplate);
        player.getHand().add(stadium);

        player.setPlayedStadiumThisTurn(true);

        assertThrows(InvalidMoveException.class, () -> validator.validatePlayTrainer(player, stadium));
    }

    @Test
    void testPlayTrainer_Success() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance potion = new CardInstance("potion-1", potionTemplate);
        player.getHand().add(potion);

        assertDoesNotThrow(() -> validator.validatePlayTrainer(player, potion));
    }

    @Test
    void testRetreat_NotActivePokemon() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance active = new CardInstance("pika-active", pikachuTemplate);
        CardInstance benchTarget = new CardInstance("pika-bench", pikachuTemplate);
        player.getBench().add(benchTarget);

        // active is not set as active in player
        assertThrows(InvalidMoveException.class, () -> validator.validateRetreat(null, player, active, benchTarget));
    }

    @Test
    void testRetreat_TargetNotInBench() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance active = new CardInstance("pika-active", pikachuTemplate);
        player.setActivePokemon(active);
        CardInstance benchTarget = new CardInstance("pika-bench", pikachuTemplate);

        // benchTarget not added to bench
        assertThrows(InvalidMoveException.class, () -> validator.validateRetreat(null, player, active, benchTarget));
    }

    @Test
    void testRetreat_AlreadyRetreatedThisTurn() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance active = new CardInstance("pika-active", pikachuTemplate);
        CardInstance benchTarget = new CardInstance("pika-bench", pikachuTemplate);
        player.setActivePokemon(active);
        player.getBench().add(benchTarget);

        player.setRetreatedThisTurn(true);

        assertThrows(InvalidMoveException.class, () -> validator.validateRetreat(null, player, active, benchTarget));
    }

    @Test
    void testRetreat_SleepRestriction() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance active = new CardInstance("pika-active", pikachuTemplate);
        CardInstance benchTarget = new CardInstance("pika-bench", pikachuTemplate);
        player.setActivePokemon(active);
        player.getBench().add(benchTarget);

        active.applyStatus(StatusEffect.SLEEP);

        assertThrows(InvalidMoveException.class, () -> validator.validateRetreat(null, player, active, benchTarget));
    }

    @Test
    void testRetreat_ParalysisRestriction() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance active = new CardInstance("pika-active", pikachuTemplate);
        CardInstance benchTarget = new CardInstance("pika-bench", pikachuTemplate);
        player.setActivePokemon(active);
        player.getBench().add(benchTarget);

        active.applyStatus(StatusEffect.PARALYSIS);

        assertThrows(InvalidMoveException.class, () -> validator.validateRetreat(null, player, active, benchTarget));
    }

    @Test
    void testRetreat_InsufficientEnergyCost() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance active = new CardInstance("pika-active", raichuTemplate); // Raichu retreat cost is 2 Colorless
        CardInstance benchTarget = new CardInstance("pika-bench", pikachuTemplate);
        player.setActivePokemon(active);
        player.getBench().add(benchTarget);

        // Attach only 1 energy (needs 2)
        CardInstance energy = new CardInstance("energy-1", energyTemplateGrass);
        active.attachEnergy(energy);

        assertThrows(InvalidMoveException.class, () -> validator.validateRetreat(null, player, active, benchTarget));
    }

    @Test
    void testRetreat_Success() {
        PlayerState player = new PlayerState("player-1", "Alice");
        CardInstance active = new CardInstance("pika-active", raichuTemplate); // Retreat cost = 2
        CardInstance benchTarget = new CardInstance("pika-bench", pikachuTemplate);
        player.setActivePokemon(active);
        player.getBench().add(benchTarget);

        active.attachEnergy(new CardInstance("energy-1", energyTemplateGrass));
        active.attachEnergy(new CardInstance("energy-2", energyTemplateFire));

        assertDoesNotThrow(() -> validator.validateRetreat(null, player, active, benchTarget));
    }

    private BoardState createTestBoard() {
        PlayerState p1 = new PlayerState("player-1", "Alice");
        PlayerState p2 = new PlayerState("player-2", "Bob");
        return new BoardState("match-1", p1, p2);
    }

    @Test
    void testAttack_PlayerNotFound() {
        BoardState board = createTestBoard();
        assertThrows(InvalidMoveException.class, () -> validator.validateAttack(board, "unknown-player", "Thunder Shock"));
    }

    @Test
    void testAttack_NotActivePlayerTurn() {
        BoardState board = createTestBoard();
        board.setCurrentTurnOwnerId("player-2"); // Bob's turn
        
        // Alice ("player-1") tries to attack
        assertThrows(InvalidMoveException.class, () -> validator.validateAttack(board, "player-1", "Thunder Shock"));
    }

    @Test
    void testAttack_NotMainPhase() {
        BoardState board = createTestBoard();
        board.setCurrentTurnOwnerId("player-1");
        board.setPhase(TurnPhase.DRAW); // Draw phase, not Main

        assertThrows(InvalidMoveException.class, () -> validator.validateAttack(board, "player-1", "Thunder Shock"));
    }

    @Test
    void testAttack_StartingPlayerFirstTurnRestriction() {
        BoardState board = createTestBoard();
        board.setCurrentTurnOwnerId("player-1");
        board.setPhase(TurnPhase.MAIN);
        board.setTurnNumber(1);

        assertThrows(InvalidMoveException.class, () -> validator.validateAttack(board, "player-1", "Thunder Shock"));
    }

    @Test
    void testAttack_NoActivePokemon() {
        BoardState board = createTestBoard();
        board.setCurrentTurnOwnerId("player-1");
        board.setPhase(TurnPhase.MAIN);
        board.setTurnNumber(2); // Turn 2, Alice can attack

        // Alice has no active pokemon
        assertThrows(InvalidMoveException.class, () -> validator.validateAttack(board, "player-1", "Thunder Shock"));
    }

    @Test
    void testAttack_AttackNotFoundOnPokemon() {
        BoardState board = createTestBoard();
        board.setCurrentTurnOwnerId("player-1");
        board.setPhase(TurnPhase.MAIN);
        board.setTurnNumber(2);

        CardInstance active = new CardInstance("pika-active", pikachuTemplate);
        board.getPlayer1().setActivePokemon(active);

        assertThrows(InvalidMoveException.class, () -> validator.validateAttack(board, "player-1", "NonExistentAttack"));
    }

    @Test
    void testAttack_EnergyCostColorMismatch() {
        BoardState board = createTestBoard();
        board.setCurrentTurnOwnerId("player-1");
        board.setPhase(TurnPhase.MAIN);
        board.setTurnNumber(2);

        CardInstance active = new CardInstance("pika-active", pikachuTemplate); // Thunder Shock requires 1 LIGHTNING
        board.getPlayer1().setActivePokemon(active);

        // Attach Grass energy (wrong color)
        CardInstance wrongEnergy = new CardInstance("energy-grass", energyTemplateGrass);
        active.attachEnergy(wrongEnergy);

        assertThrows(InvalidMoveException.class, () -> validator.validateAttack(board, "player-1", "Thunder Shock"));
    }

    @Test
    void testAttack_EnergyCostColorlessMismatch() {
        BoardState board = createTestBoard();
        board.setCurrentTurnOwnerId("player-1");
        board.setPhase(TurnPhase.MAIN);
        board.setTurnNumber(2);

        // Raichu's Thunderbolt requires 2 LIGHTNING energy
        CardTemplate complexRaichuTemplate = new CardTemplate(
                "raichu-custom", "Raichu", CardType.POKEMON, List.of("Stage 1"),
                90, List.of(EnergyType.LIGHTNING), null, 0, null, 0, null,
                List.of(Attack.of("Electro Ball", List.of(new EnergyCost(EnergyType.LIGHTNING, 1), new EnergyCost(EnergyType.COLORLESS, 1)), 40, "", "")),
                null, ""
        );
        CardInstance active = new CardInstance("raichu-active", complexRaichuTemplate);
        board.getPlayer1().setActivePokemon(active);

        // Attach only 1 lightning energy (possesses lightning, but total count is 1, needs 1 colorless extra)
        CardTemplate lightningTemplate = new CardTemplate("elec", "Lightning Energy", CardType.ENERGY, List.of("Basic"), 0, List.of(EnergyType.LIGHTNING), null, 0, null, 0, null, null, null, "");
        active.attachEnergy(new CardInstance("e-1", lightningTemplate));

        assertThrows(InvalidMoveException.class, () -> validator.validateAttack(board, "player-1", "Electro Ball"));
    }

    @Test
    void testAttack_Success() {
        BoardState board = createTestBoard();
        board.setCurrentTurnOwnerId("player-1");
        board.setPhase(TurnPhase.MAIN);
        board.setTurnNumber(2);

        CardInstance active = new CardInstance("pika-active", pikachuTemplate); // Requires 1 LIGHTNING
        board.getPlayer1().setActivePokemon(active);

        CardTemplate lightningTemplate = new CardTemplate("elec", "Lightning Energy", CardType.ENERGY, List.of("Basic"), 0, List.of(EnergyType.LIGHTNING), null, 0, null, 0, null, null, null, "");
        active.attachEnergy(new CardInstance("e-1", lightningTemplate));

        assertDoesNotThrow(() -> validator.validateAttack(board, "player-1", "Thunder Shock"));
    }

    @Test
    void testAttack_SleepRestriction() {
        BoardState board = createTestBoard();
        board.setCurrentTurnOwnerId("player-1");
        board.setPhase(TurnPhase.MAIN);
        board.setTurnNumber(2);

        CardInstance active = new CardInstance("pika-active", pikachuTemplate);
        active.applyStatus(StatusEffect.SLEEP);
        board.getPlayer1().setActivePokemon(active);

        CardTemplate lightningTemplate = new CardTemplate("elec", "Lightning Energy", CardType.ENERGY, List.of("Basic"), 0, List.of(EnergyType.LIGHTNING), null, 0, null, 0, null, null, null, "");
        active.attachEnergy(new CardInstance("e-1", lightningTemplate));

        InvalidMoveException ex = assertThrows(InvalidMoveException.class, () -> validator.validateAttack(board, "player-1", "Thunder Shock"));
        assertEquals("An active Pokémon that is Asleep cannot attack", ex.getMessage());
    }

    @Test
    void testAttack_ParalysisRestriction() {
        BoardState board = createTestBoard();
        board.setCurrentTurnOwnerId("player-1");
        board.setPhase(TurnPhase.MAIN);
        board.setTurnNumber(2);

        CardInstance active = new CardInstance("pika-active", pikachuTemplate);
        active.applyStatus(StatusEffect.PARALYSIS);
        board.getPlayer1().setActivePokemon(active);

        CardTemplate lightningTemplate = new CardTemplate("elec", "Lightning Energy", CardType.ENERGY, List.of("Basic"), 0, List.of(EnergyType.LIGHTNING), null, 0, null, 0, null, null, null, "");
        active.attachEnergy(new CardInstance("e-1", lightningTemplate));

        InvalidMoveException ex = assertThrows(InvalidMoveException.class, () -> validator.validateAttack(board, "player-1", "Thunder Shock"));
        assertEquals("An active Pokémon that is Paralyzed cannot attack", ex.getMessage());
    }

    @Test
    void testAttack_NoCost() {
        BoardState board = createTestBoard();
        board.setCurrentTurnOwnerId("player-1");
        board.setPhase(TurnPhase.MAIN);
        board.setTurnNumber(2);

        // Attack with null cost
        CardTemplate pikaNoCostTemplate = new CardTemplate(
                "xy1-1", "Pikachu", CardType.POKEMON, List.of("Basic"),
                60, List.of(EnergyType.LIGHTNING), null, 0, null, 0, null,
                List.of(Attack.of("Zero Cost Attack", null, 0, "", "")),
                null, ""
        );
        CardInstance active = new CardInstance("pika-active", pikaNoCostTemplate);
        board.getPlayer1().setActivePokemon(active);

        assertDoesNotThrow(() -> validator.validateAttack(board, "player-1", "Zero Cost Attack"));
    }

    @Test
    void testAttack_EmptyCost() {
        BoardState board = createTestBoard();
        board.setCurrentTurnOwnerId("player-1");
        board.setPhase(TurnPhase.MAIN);
        board.setTurnNumber(2);

        // Attack with empty cost list
        CardTemplate pikaEmptyCostTemplate = new CardTemplate(
                "xy1-1", "Pikachu", CardType.POKEMON, List.of("Basic"),
                60, List.of(EnergyType.LIGHTNING), null, 0, null, 0, null,
                List.of(Attack.of("Zero Cost Attack", List.of(), 0, "", "")),
                null, ""
        );
        CardInstance active = new CardInstance("pika-active", pikaEmptyCostTemplate);
        board.getPlayer1().setActivePokemon(active);

        assertDoesNotThrow(() -> validator.validateAttack(board, "player-1", "Zero Cost Attack"));
    }

    @Test
    void testAttack_EnergyCardWithNullOrEmptyTypes() {
        BoardState board = createTestBoard();
        board.setCurrentTurnOwnerId("player-1");
        board.setPhase(TurnPhase.MAIN);
        board.setTurnNumber(2);

        CardInstance active = new CardInstance("pika-active", pikachuTemplate); // requires 1 LIGHTNING
        board.getPlayer1().setActivePokemon(active);

        // Attach an energy card with null types
        CardTemplate nullTypesEnergy = new CardTemplate(
                "null-energy", "Null Energy", CardType.ENERGY, List.of("Basic"),
                0, null, null, 0, null, 0, null, null, null, ""
        );
        active.attachEnergy(new CardInstance("e-null", nullTypesEnergy));

        // Validation should fail because null types means it won't count as LIGHTNING
        assertThrows(InvalidMoveException.class, () -> validator.validateAttack(board, "player-1", "Thunder Shock"));

        // Now test empty types
        CardInstance active2 = new CardInstance("pika-active2", pikachuTemplate);
        board.getPlayer1().setActivePokemon(active2);

        CardTemplate emptyTypesEnergy = new CardTemplate(
                "empty-energy", "Empty Energy", CardType.ENERGY, List.of("Basic"),
                0, List.of(), null, 0, null, 0, null, null, null, ""
        );
        active2.attachEnergy(new CardInstance("e-empty", emptyTypesEnergy));

        assertThrows(InvalidMoveException.class, () -> validator.validateAttack(board, "player-1", "Thunder Shock"));
    }

    @Test
    void testAttack_EnergyCostAnyOrderWithApiCards() {
        BoardState board = createTestBoard();
        board.setCurrentTurnOwnerId("player-1");
        board.setPhase(TurnPhase.MAIN);
        board.setTurnNumber(2);

        // Attack "Ember" requires 1 FIRE and 1 COLORLESS
        CardTemplate charmanderTemplate = new CardTemplate(
                "xy1-custom", "Charmander", CardType.POKEMON, List.of("Basic"),
                60, List.of(EnergyType.FIRE), null, 0, null, 0, null,
                List.of(Attack.of("Ember", List.of(
                        new EnergyCost(EnergyType.FIRE, 1),
                        new EnergyCost(EnergyType.COLORLESS, 1)
                ), 30, "", "")),
                null, ""
        );

        // Scenario 1: Attach Grass Energy (API card, types list is empty) then Fire Energy (API card, types list is empty)
        CardInstance active1 = new CardInstance("charmander-1", charmanderTemplate);
        board.getPlayer1().setActivePokemon(active1);

        CardTemplate apiGrassEnergy = new CardTemplate(
                "api-grass", "Grass Energy", CardType.ENERGY, List.of("Basic"),
                0, List.of(), null, 0, null, 0, null, null, null, ""
        );
        CardTemplate apiFireEnergy = new CardTemplate(
                "api-fire", "Fire Energy", CardType.ENERGY, List.of("Basic"),
                0, List.of(), null, 0, null, 0, null, null, null, ""
        );

        active1.attachEnergy(new CardInstance("e-grass-1", apiGrassEnergy));
        active1.attachEnergy(new CardInstance("e-fire-1", apiFireEnergy));

        // Validation should succeed because the fallback infers Grass and Fire by name,
        // and Grass satisfies the Colorless requirement while Fire satisfies the specific Fire requirement.
        assertDoesNotThrow(() -> validator.validateAttack(board, "player-1", "Ember"));

        // Scenario 2: Attach Fire Energy first, then Grass Energy
        CardInstance active2 = new CardInstance("charmander-2", charmanderTemplate);
        board.getPlayer1().setActivePokemon(active2);

        active2.attachEnergy(new CardInstance("e-fire-2", apiFireEnergy));
        active2.attachEnergy(new CardInstance("e-grass-2", apiGrassEnergy));

        // Should also succeed
        assertDoesNotThrow(() -> validator.validateAttack(board, "player-1", "Ember"));
    }

    // ==========================================
    // DAMAGE CALCULATOR TESTS
    // ==========================================

    @Test
    void testCalculateDamage_BaseZeroOrNegative() {
        CardInstance attacker = new CardInstance("a", pikachuTemplate);
        CardInstance defender = new CardInstance("d", pikachuTemplate);
        Attack zeroAttack = Attack.of("Zero", List.of(), 0, "", "");
        Attack negativeAttack = Attack.of("Negative", List.of(), -10, "", "");

        assertEquals(0, damageCalculator.calculateDamage(attacker, defender, zeroAttack, null));
        assertEquals(0, damageCalculator.calculateDamage(attacker, defender, negativeAttack, null));
    }

    @Test
    void testCalculateDamage_MuscleBandAttackerTool() {
        CardInstance attacker = new CardInstance("a", pikachuTemplate);
        CardInstance defender = new CardInstance("d", pikachuTemplate);
        Attack attack = Attack.of("Test", List.of(), 20, "", "");

        // Muscle Band tool template
        CardTemplate muscleBandTemplate = new CardTemplate("xy1-121", "Muscle Band", CardType.TRAINER, List.of("Tool"), 0, null, null, 0, null, 0, null, null, "", "");
        attacker.setAttachedTool(new CardInstance("tool-1", muscleBandTemplate));

        // Base 20 + 20 from Muscle Band = 40
        assertEquals(40, damageCalculator.calculateDamage(attacker, defender, attack, null));
    }

    @Test
    void testCalculateDamage_WeaknessDuplication() {
        CardInstance attacker = new CardInstance("a", pikachuTemplate); // LIGHTNING attacker
        Attack attack = Attack.of("Test", List.of(), 30, "", "");
        
        // Defender has weakness to LIGHTNING
        CardTemplate fireWeakTemplate = new CardTemplate(
                "custom-weak", "Weak Defender", CardType.POKEMON, List.of("Basic"),
                60, List.of(EnergyType.FIRE), EnergyType.LIGHTNING, 2, // Weakness to LIGHTNING
                null, 0, null, null, null, ""
        );
        CardInstance defender = new CardInstance("d", fireWeakTemplate);

        // Base 30 * 2 (weakness) = 60
        assertEquals(60, damageCalculator.calculateDamage(attacker, defender, attack, null));
    }

    @Test
    void testCalculateDamage_ResistanceSubtraction() {
        CardInstance attacker = new CardInstance("a", pikachuTemplate); // LIGHTNING attacker
        Attack attack = Attack.of("Test", List.of(), 30, "", "");

        // Defender has resistance to LIGHTNING (-20)
        CardTemplate resistTemplate = new CardTemplate(
                "custom-resist", "Resist Defender", CardType.POKEMON, List.of("Basic"),
                60, List.of(EnergyType.FIRE), null, 0,
                EnergyType.LIGHTNING, -20, null, null, null, "" // Resistance LIGHTNING -20
        );
        CardInstance defender = new CardInstance("d", resistTemplate);

        // Base 30 - 20 (resistance) = 10
        assertEquals(10, damageCalculator.calculateDamage(attacker, defender, attack, null));
    }

    @Test
    void testCalculateDamage_ResistanceCappedAtZeroBeforeHardCharm() {
        CardInstance attacker = new CardInstance("a", pikachuTemplate); // LIGHTNING attacker
        Attack attack = Attack.of("Test", List.of(), 10, "", "");

        // Defender resistance LIGHTNING -20
        CardTemplate resistTemplate = new CardTemplate(
                "custom-resist", "Resist Defender", CardType.POKEMON, List.of("Basic"),
                60, List.of(EnergyType.FIRE), null, 0,
                EnergyType.LIGHTNING, -20, null, null, null, ""
        );
        CardInstance defender = new CardInstance("d", resistTemplate);

        // Base 10 - 20 (resistance) = -10 -> capped at 0
        assertEquals(0, damageCalculator.calculateDamage(attacker, defender, attack, null));
    }

    @Test
    void testCalculateDamage_HardCharmDefenderTool() {
        CardInstance attacker = new CardInstance("a", pikachuTemplate);
        CardInstance defender = new CardInstance("d", pikachuTemplate);
        Attack attack30 = Attack.of("Test30", List.of(), 30, "", "");
        Attack attack10 = Attack.of("Test10", List.of(), 10, "", "");

        // Hard Charm tool template
        CardTemplate hardCharmTemplate = new CardTemplate("xy1-119", "Hard Charm", CardType.TRAINER, List.of("Tool"), 0, null, null, 0, null, 0, null, null, "", "");
        defender.setAttachedTool(new CardInstance("tool-2", hardCharmTemplate));

        // Base 30 - 20 from Hard Charm = 10
        assertEquals(10, damageCalculator.calculateDamage(attacker, defender, attack30, null));

        // Base 10 - 20 from Hard Charm = -10 -> capped at 0
        assertEquals(0, damageCalculator.calculateDamage(attacker, defender, attack10, null));
    }

    // ==========================================
    // STATUS EFFECT MANAGER TESTS
    // ==========================================

    @Test
    void testStatusEffectManager_NullCheck() {
        assertDoesNotThrow(() -> statusManager.processBetweenTurns(null));
    }

    @Test
    void testStatusEffectManager_Poison() {
        CardInstance pika = new CardInstance("pika", pikachuTemplate);
        pika.applyStatus(StatusEffect.POISON);

        statusManager.processBetweenTurns(pika);

        // Poison adds 1 damage counter between turns
        assertEquals(1, pika.getDamageCounters());
    }

    @Test
    void testStatusEffectManager_BurnTails() {
        CardInstance pika = new CardInstance("pika", pikachuTemplate);
        pika.applyStatus(StatusEffect.BURN);

        // Setup coin flip to tails (false) -> takes 2 damage counters
        coinService.setNextFlipResult(false);

        statusManager.processBetweenTurns(pika);

        assertEquals(2, pika.getDamageCounters());
        // Burn remains until cured by cards/evolution, so it should still have BURN status
        assertTrue(pika.hasStatus(StatusEffect.BURN));
    }

    @Test
    void testStatusEffectManager_BurnHeads() {
        CardInstance pika = new CardInstance("pika", pikachuTemplate);
        pika.applyStatus(StatusEffect.BURN);

        // Setup coin flip to heads (true) -> takes 0 damage counters
        coinService.setNextFlipResult(true);

        statusManager.processBetweenTurns(pika);

        assertEquals(0, pika.getDamageCounters());
        assertTrue(pika.hasStatus(StatusEffect.BURN));
    }

    @Test
    void testStatusEffectManager_SleepPersists() {
        CardInstance pika = new CardInstance("pika", pikachuTemplate);
        pika.applyStatus(StatusEffect.SLEEP);

        // Sleep resolves: flip tails (false) -> remains asleep
        coinService.setNextFlipResult(false);

        statusManager.processBetweenTurns(pika);

        assertTrue(pika.hasStatus(StatusEffect.SLEEP));
    }

    @Test
    void testStatusEffectManager_SleepCured() {
        CardInstance pika = new CardInstance("pika", pikachuTemplate);
        pika.applyStatus(StatusEffect.SLEEP);

        // Sleep resolves: flip heads (true) -> wakes up
        coinService.setNextFlipResult(true);

        statusManager.processBetweenTurns(pika);

        assertFalse(pika.hasStatus(StatusEffect.SLEEP));
    }

    @Test
    void testStatusEffectManager_ParalysisCuredAutomatically() {
        CardInstance pika = new CardInstance("pika", pikachuTemplate);
        pika.applyStatus(StatusEffect.PARALYSIS);

        statusManager.processBetweenTurns(pika);

        // Paralysis is cured automatically between turns
        assertFalse(pika.hasStatus(StatusEffect.PARALYSIS));
    }

    @Test
    void testStatusEffectManager_MutualExclusion() {
        CardInstance pika = new CardInstance("pika", pikachuTemplate);

        statusManager.applyStatus(pika, StatusEffect.SLEEP);
        assertTrue(pika.hasStatus(StatusEffect.SLEEP));

        // Sleep, Confusion, Paralysis are mutually exclusive
        statusManager.applyStatus(pika, StatusEffect.CONFUSION);
        assertTrue(pika.hasStatus(StatusEffect.CONFUSION));
        assertFalse(pika.hasStatus(StatusEffect.SLEEP));

        statusManager.applyStatus(pika, StatusEffect.PARALYSIS);
        assertTrue(pika.hasStatus(StatusEffect.PARALYSIS));
        assertFalse(pika.hasStatus(StatusEffect.CONFUSION));

        // Poison and Burn are not mutually exclusive and can coexist
        statusManager.applyStatus(pika, StatusEffect.POISON);
        statusManager.applyStatus(pika, StatusEffect.BURN);
        assertTrue(pika.hasStatus(StatusEffect.PARALYSIS));
        assertTrue(pika.hasStatus(StatusEffect.POISON));
        assertTrue(pika.hasStatus(StatusEffect.BURN));

        // Remove single status check
        statusManager.removeStatus(pika, StatusEffect.POISON);
        assertFalse(pika.hasStatus(StatusEffect.POISON));
        assertTrue(pika.hasStatus(StatusEffect.BURN));

        // Clear all statuses check
        statusManager.clearAllStatus(pika);
        assertFalse(pika.hasStatus(StatusEffect.BURN));
        assertFalse(pika.hasStatus(StatusEffect.PARALYSIS));
    }

    @Test
    void testCoinFlipStatePopulationAndSnapshotMapping() {
        BoardState board = createTestBoard();
        CardInstance pika = new CardInstance("pika-active", pikachuTemplate);
        board.getPlayer1().setActivePokemon(pika);
        pika.applyStatus(StatusEffect.SLEEP);

        // Setup coin flip to heads (true) -> wakes up
        coinService.setNextFlipResult(true);
        statusManager.processBetweenTurns(pika, board, "Alice");

        // Assert lastCoinFlip is populated
        assertNotNull(board.getLastCoinFlip());
        assertEquals("player-1", board.getLastCoinFlip().playerId());
        assertEquals("SLEEP_CHECK", board.getLastCoinFlip().reason());
        assertTrue(board.getLastCoinFlip().isHeads());
        assertTrue(board.getLastCoinFlip().timestamp() > 0);

        // Snapshot mapping check
        com.team.pokemontcg.dto.GameStateSnapshot snapshot = com.team.pokemontcg.dto.GameStateSnapshot.create(board, "player-1");
        assertNotNull(snapshot.lastCoinFlip());
        assertEquals("player-1", snapshot.lastCoinFlip().playerId());
        assertEquals("SLEEP_CHECK", snapshot.lastCoinFlip().reason());
        assertTrue(snapshot.lastCoinFlip().isHeads());
    }

    @Test
    void testStatusEffectManager_PoisonWithBoard() {
        BoardState board = createTestBoard();
        CardInstance pika = new CardInstance("pika-active", pikachuTemplate);
        board.getPlayer1().setActivePokemon(pika);
        pika.applyStatus(StatusEffect.POISON);

        statusManager.processBetweenTurns(pika, board, "Alice");

        assertEquals(1, pika.getDamageCounters());
        boolean hasPoisonLog = board.getLogs().stream().anyMatch(log -> log.contains("Envenenamiento"));
        assertTrue(hasPoisonLog);
    }

    @Test
    void testStatusEffectManager_BurnPlayer1Tails() {
        BoardState board = createTestBoard();
        CardInstance pika = new CardInstance("pika-active", pikachuTemplate);
        board.getPlayer1().setActivePokemon(pika);
        pika.applyStatus(StatusEffect.BURN);

        coinService.setNextFlipResult(false); // tails -> 2 counters
        statusManager.processBetweenTurns(pika, board, "Alice");

        assertEquals(2, pika.getDamageCounters());
        assertNotNull(board.getLastCoinFlip());
        assertEquals("player-1", board.getLastCoinFlip().playerId());
        assertFalse(board.getLastCoinFlip().isHeads());
        boolean hasBurnLog = board.getLogs().stream().anyMatch(log -> log.contains("Quemadura") && log.contains("Cruz"));
        assertTrue(hasBurnLog);
    }

    @Test
    void testStatusEffectManager_BurnPlayer1Heads() {
        BoardState board = createTestBoard();
        CardInstance pika = new CardInstance("pika-active", pikachuTemplate);
        board.getPlayer1().setActivePokemon(pika);
        pika.applyStatus(StatusEffect.BURN);

        coinService.setNextFlipResult(true); // heads -> 0 counters
        statusManager.processBetweenTurns(pika, board, "Alice");

        assertEquals(0, pika.getDamageCounters());
        assertNotNull(board.getLastCoinFlip());
        assertEquals("player-1", board.getLastCoinFlip().playerId());
        assertTrue(board.getLastCoinFlip().isHeads());
    }

    @Test
    void testStatusEffectManager_BurnPlayer2Tails() {
        BoardState board = createTestBoard();
        CardInstance pika = new CardInstance("pika-active", pikachuTemplate);
        board.getPlayer2().setActivePokemon(pika);
        pika.applyStatus(StatusEffect.BURN);

        coinService.setNextFlipResult(false); // tails -> 2 counters
        statusManager.processBetweenTurns(pika, board, "Bob");

        assertEquals(2, pika.getDamageCounters());
        assertNotNull(board.getLastCoinFlip());
        assertEquals("player-2", board.getLastCoinFlip().playerId());
        assertFalse(board.getLastCoinFlip().isHeads());
    }

    @Test
    void testStatusEffectManager_BurnNeitherTails() {
        BoardState board = createTestBoard();
        CardInstance pika = new CardInstance("pika-active", pikachuTemplate);
        // Do not set it as active on player1 or player2
        pika.applyStatus(StatusEffect.BURN);

        coinService.setNextFlipResult(false);
        statusManager.processBetweenTurns(pika, board, "Charlie");

        assertEquals(2, pika.getDamageCounters());
        assertNotNull(board.getLastCoinFlip());
        assertEquals("", board.getLastCoinFlip().playerId());
    }

    @Test
    void testStatusEffectManager_SleepPlayer2Heads() {
        BoardState board = createTestBoard();
        CardInstance pika = new CardInstance("pika-active", pikachuTemplate);
        board.getPlayer2().setActivePokemon(pika);
        pika.applyStatus(StatusEffect.SLEEP);

        coinService.setNextFlipResult(true); // wakes up
        statusManager.processBetweenTurns(pika, board, "Bob");

        assertFalse(pika.hasStatus(StatusEffect.SLEEP));
        assertEquals("player-2", board.getLastCoinFlip().playerId());
        assertTrue(board.getLastCoinFlip().isHeads());
    }

    @Test
    void testStatusEffectManager_SleepPlayer2Tails() {
        BoardState board = createTestBoard();
        CardInstance pika = new CardInstance("pika-active", pikachuTemplate);
        board.getPlayer2().setActivePokemon(pika);
        pika.applyStatus(StatusEffect.SLEEP);

        coinService.setNextFlipResult(false); // remains asleep
        statusManager.processBetweenTurns(pika, board, "Bob");

        assertTrue(pika.hasStatus(StatusEffect.SLEEP));
        assertEquals("player-2", board.getLastCoinFlip().playerId());
        assertFalse(board.getLastCoinFlip().isHeads());
    }

    @Test
    void testStatusEffectManager_SleepNeitherHeads() {
        BoardState board = createTestBoard();
        CardInstance pika = new CardInstance("pika-active", pikachuTemplate);
        pika.applyStatus(StatusEffect.SLEEP);

        coinService.setNextFlipResult(true);
        statusManager.processBetweenTurns(pika, board, "Charlie");

        assertFalse(pika.hasStatus(StatusEffect.SLEEP));
        assertEquals("", board.getLastCoinFlip().playerId());
    }

    @Test
    void testStatusEffectManager_ParalysisWithBoard() {
        BoardState board = createTestBoard();
        CardInstance pika = new CardInstance("pika-active", pikachuTemplate);
        pika.applyStatus(StatusEffect.PARALYSIS);

        statusManager.processBetweenTurns(pika, board, "Alice");

        assertFalse(pika.hasStatus(StatusEffect.PARALYSIS));
        boolean hasParaLog = board.getLogs().stream().anyMatch(log -> log.contains("Parálisis"));
        assertTrue(hasParaLog);
    }

    // Deterministic Mock Coin Service
    private static class MockCoinService implements CoinService {
        private boolean nextFlipResult = true;

        public void setNextFlipResult(boolean result) {
            this.nextFlipResult = result;
        }

        @Override
        public boolean flip() {
            return nextFlipResult;
        }
    }
}
