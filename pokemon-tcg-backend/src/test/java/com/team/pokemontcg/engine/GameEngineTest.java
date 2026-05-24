package com.team.pokemontcg.engine;

import com.team.pokemontcg.engine.exception.InvalidMoveException;
import com.team.pokemontcg.engine.model.*;
import com.team.pokemontcg.service.BotService;
import com.team.pokemontcg.dto.GameActionRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GameEngineTest {

    private GameEngineFacade facade;
    private BoardState board;
    private MockCoinService coinService;

    // Helper Card Templates
    private CardTemplate pikachuTemplate;
    private CardTemplate raichuTemplate;
    private CardTemplate charmanderTemplate;
    private CardTemplate energyTemplateGrass;
    private CardTemplate energyTemplateFire;
    private CardTemplate potionTemplate;

    @BeforeEach
    void setUp() {
        coinService = new MockCoinService();
        facade = new GameEngineFacadeImpl(coinService);
        board = facade.createGame("match-1", "player-1", "Alice", "player-2", "Bob");

        // Define base templates
        pikachuTemplate = new CardTemplate(
                "xy1-1", "Pikachu", CardType.POKEMON, List.of("Basic"),
                60, List.of(EnergyType.LIGHTNING), EnergyType.FIGHTING, 2,
                EnergyType.METAL, -20, List.of(new EnergyCost(EnergyType.COLORLESS, 1)),
                List.of(Attack.of("Thunder Shock", List.of(new EnergyCost(EnergyType.LIGHTNING, 1)), 20, "Paraliza",
                        "APPLY_PARALYSIS")),
                null, "");

        raichuTemplate = new CardTemplate(
                "xy1-2", "Raichu", CardType.POKEMON, List.of("Stage 1", "Evolves from Pikachu"),
                90, List.of(EnergyType.LIGHTNING), EnergyType.FIGHTING, 2,
                EnergyType.METAL, -20, List.of(new EnergyCost(EnergyType.COLORLESS, 1)),
                List.of(Attack.of("Thunderbolt", List.of(new EnergyCost(EnergyType.LIGHTNING, 2)), 60, "Heavy damage",
                        "")),
                null, "");

        charmanderTemplate = new CardTemplate(
                "xy1-3", "Charmander", CardType.POKEMON, List.of("Basic"),
                50, List.of(EnergyType.FIRE), EnergyType.WATER, 2,
                null, 0, List.of(new EnergyCost(EnergyType.COLORLESS, 1)),
                List.of(Attack.of("Ember", List.of(new EnergyCost(EnergyType.FIRE, 1)), 30, "Lanza moneda",
                        "FLIP_COIN_FAIL")),
                null, "");

        energyTemplateGrass = new CardTemplate(
                "xy1-100", "Grass Energy", CardType.ENERGY, List.of("Basic"),
                0, List.of(EnergyType.GRASS), null, 0, null, 0, null, null, null, "");

        energyTemplateFire = new CardTemplate(
                "xy1-101", "Fire Energy", CardType.ENERGY, List.of("Basic"),
                0, List.of(EnergyType.FIRE), null, 0, null, 0, null, null, null, "");

        potionTemplate = new CardTemplate(
                "xy1-102", "Potion", CardType.TRAINER, List.of("Item"),
                0, null, null, 0, null, 0, null, null, "POTION", "");
    }

    private List<CardInstance> createDeck(CardTemplate template, int size) {
        List<CardInstance> deck = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            deck.add(new CardInstance("card-" + template.name() + "-" + i, template));
        }
        return deck;
    }

    @Test
    void testInitialSetupAndInteractiveMulligan() {
        // Create Alice deck with 0 basic Pokemon (mulligan deck)
        List<CardInstance> aliceDeck = createDeck(energyTemplateGrass, 60);
        // Bob deck has normal Pikachu cards
        List<CardInstance> bobDeck = createDeck(pikachuTemplate, 60);

        facade.setupMatch(board, aliceDeck, bobDeck);

        // Verify setup state
        assertEquals(GameStatus.SETUP, board.getStatus());
        assertEquals(TurnPhase.SETUP, board.getPhase());
        assertEquals(7, board.getPlayer1().getHand().size());
        assertEquals(7, board.getPlayer2().getHand().size());

        // Alice hand must have zero basic Pokemon
        boolean aliceHasBasic = board.getPlayer1().getHand().stream()
                .anyMatch(c -> c.getTemplate().isBasicPokemon());
        assertFalse(aliceHasBasic);

        // Alice declares Mulligan
        facade.declareMulligan(board, "player-1");

        // Alice hand size goes back to 7 after shuffle & redraw
        assertEquals(7, board.getPlayer1().getHand().size());
        assertEquals(1, board.getPlayer1().getMulliganCount());

        // Bob can draw an extra card because of Alice's mulligan
        facade.drawMulliganCard(board, "player-2");
        assertEquals(8, board.getPlayer2().getHand().size());
    }

    @Test
    void testBasicGameplayEvolutionAndEnergyLimits() {
        // Setup simple decks with basic Pokemon
        List<CardInstance> aliceDeck = createDeck(pikachuTemplate, 50);
        aliceDeck.add(new CardInstance("alice-raichu", raichuTemplate));
        List<CardInstance> bobDeck = createDeck(charmanderTemplate, 60);

        facade.setupMatch(board, aliceDeck, bobDeck);

        // Force place Active Pokemons from hands to start match
        CardInstance alicePikachu = board.getPlayer1().getHand().stream()
                .filter(c -> c.getTemplate().isBasicPokemon()).findFirst().orElseThrow();
        CardInstance bobCharmander = board.getPlayer2().getHand().stream()
                .filter(c -> c.getTemplate().isBasicPokemon()).findFirst().orElseThrow();

        facade.selectActivePokemon(board, "player-1", alicePikachu.getInstanceId());
        facade.selectActivePokemon(board, "player-2", bobCharmander.getInstanceId());

        // Match should transition to ACTIVE and Phase DRAW/MAIN
        assertEquals(GameStatus.ACTIVE, board.getStatus());
        assertEquals(TurnPhase.MAIN, board.getPhase());

        // Alice turn owner tries to evolve Pikachu on Turn 1 -> must throw exception
        // (no evolution on first turn/turn entered play)
        CardInstance raichuInHand = new CardInstance("alice-raichu-hand", raichuTemplate);
        board.getPlayer1().getHand().add(raichuInHand);

        assertThrows(InvalidMoveException.class, () -> facade.evolvePokemon(board, "player-1",
                alicePikachu.getInstanceId(), raichuInHand.getInstanceId()));

        // Alice attaches Grass Energy
        CardInstance grassEnergy = new CardInstance("energy-grass-1", energyTemplateGrass);
        board.getPlayer1().getHand().add(grassEnergy);
        facade.attachEnergy(board, "player-1", grassEnergy.getInstanceId(), alicePikachu.getInstanceId());

        // Alice tries to attach a second energy this turn -> must throw exception
        CardInstance grassEnergy2 = new CardInstance("energy-grass-2", energyTemplateGrass);
        board.getPlayer1().getHand().add(grassEnergy2);
        assertThrows(InvalidMoveException.class, () -> facade.attachEnergy(board, "player-1",
                grassEnergy2.getInstanceId(), alicePikachu.getInstanceId()));
    }

    @Test
    void testAttackChainOfResponsibilityAndParalysisStatus() {
        // Setup simple decks with basic Pokemon
        List<CardInstance> aliceDeck = createDeck(pikachuTemplate, 60);
        List<CardInstance> bobDeck = createDeck(charmanderTemplate, 60);

        facade.setupMatch(board, aliceDeck, bobDeck);

        CardInstance alicePikachu = board.getPlayer1().getHand().stream().findFirst().orElseThrow();
        CardInstance bobCharmander = board.getPlayer2().getHand().stream().findFirst().orElseThrow();

        facade.selectActivePokemon(board, "player-1", alicePikachu.getInstanceId());
        facade.selectActivePokemon(board, "player-2", bobCharmander.getInstanceId());

        // Attach Lightning Energy to Pikachu to meet cost of "Thunder Shock"
        CardInstance lightningEnergy = new CardInstance("energy-lightning", new CardTemplate(
                "xy1-elec", "Lightning Energy", CardType.ENERGY, List.of("Basic"),
                0, List.of(EnergyType.LIGHTNING), null, 0, null, 0, null, null, null, ""));
        board.getPlayer1().getHand().add(lightningEnergy);
        facade.attachEnergy(board, "player-1", lightningEnergy.getInstanceId(), alicePikachu.getInstanceId());

        // Turn 1 initial player cannot attack -> Alice tries to attack, must throw
        assertThrows(InvalidMoveException.class, () -> facade.attack(board, "player-1", "Thunder Shock"));

        // Alice ends turn manually
        facade.endTurn(board, "player-1");

        // Now is Bob's turn (Turn 1, Player 2). Bob can attack!
        // Bob attaches Fire Energy to Charmander
        CardInstance fireEnergy = new CardInstance("energy-fire", energyTemplateFire);
        board.getPlayer2().getHand().add(fireEnergy);
        facade.attachEnergy(board, "player-2", fireEnergy.getInstanceId(), bobCharmander.getInstanceId());

        // Bob attacks using "Ember" which flips coin.
        // Setup coin to heads (true) so the prerequisite passes
        coinService.setNextFlipResult(true);

        facade.attack(board, "player-2", "Ember");

        // Verify Pikachu took 30 damage (3 counters)
        assertEquals(3, alicePikachu.getDamageCounters());

        // Check turn swapped back to Alice (Turn 2, Player 1)
        assertEquals("player-1", board.getCurrentTurnOwnerId());
    }

    @Test
    void testMutualExclusionOfStatusEffectsAndBetweenTurnsResolution() {
        CardInstance pikachu = new CardInstance("active-pika", pikachuTemplate);
        StatusEffectManager effectManager = new StatusEffectManager(coinService);

        // Apply SLEEP
        effectManager.applyStatus(pikachu, StatusEffect.SLEEP);
        assertTrue(pikachu.hasStatus(StatusEffect.SLEEP));

        // Apply CONFUSION -> must remove SLEEP (mutually exclusive)
        effectManager.applyStatus(pikachu, StatusEffect.CONFUSION);
        assertTrue(pikachu.hasStatus(StatusEffect.CONFUSION));
        assertFalse(pikachu.hasStatus(StatusEffect.SLEEP));

        // Apply POISON -> can coexist
        effectManager.applyStatus(pikachu, StatusEffect.POISON);
        assertTrue(pikachu.hasStatus(StatusEffect.CONFUSION));
        assertTrue(pikachu.hasStatus(StatusEffect.POISON));

        // Resolve between turns processing deterministically
        // (1) Poison applies 1 counter automatically.
        // (2) Sleep/Confusion/Paralysis resolution.
        // Let's check between turns
        effectManager.processBetweenTurns(pikachu);

        // Pikachu takes 10 damage from Poison
        assertEquals(1, pikachu.getDamageCounters());
    }

    @Test
    void testVictoryConditionsAndSuddenDeath() {
        // Setup simple decks with basic Pokemon
        List<CardInstance> aliceDeck = createDeck(pikachuTemplate, 60);
        List<CardInstance> bobDeck = createDeck(charmanderTemplate, 60);

        facade.setupMatch(board, aliceDeck, bobDeck);

        CardInstance alicePikachu = board.getPlayer1().getHand().stream().findFirst().orElseThrow();
        CardInstance bobCharmander = board.getPlayer2().getHand().stream().findFirst().orElseThrow();

        facade.selectActivePokemon(board, "player-1", alicePikachu.getInstanceId());
        facade.selectActivePokemon(board, "player-2", bobCharmander.getInstanceId());

        // Put Pikachu HP down to 10 remaining (5 counters)
        alicePikachu.setDamageCounters(5);
        // Put Charmander HP down to 10 remaining (4 counters)
        bobCharmander.setDamageCounters(4);

        // Setup mutual knockout: we trigger checkBoardKnockouts with both having lethal
        // damage counters
        alicePikachu.addDamageCounters(1); // total 6 (60 damage -> KO)
        bobCharmander.addDamageCounters(1); // total 5 (50 damage -> KO)

        VictoryConditionChecker checker = new VictoryConditionChecker();
        checker.checkBoardKnockouts(board);

        // Both are knocked out simultaneously. Since neither has bench Pokemon, mutual
        // KO leads to sudden death or specific condition
        assertEquals("SUDDEN_DEATH", board.getWinnerId());
        assertEquals(GameStatus.FINISHED, board.getStatus());
    }

    @Test
    void testPlayTrainerCard() {
        // Setup simple decks with basic Pokemon
        List<CardInstance> aliceDeck = createDeck(pikachuTemplate, 60);
        List<CardInstance> bobDeck = createDeck(charmanderTemplate, 60);
        facade.setupMatch(board, aliceDeck, bobDeck);

        CardInstance alicePikachu = board.getPlayer1().getHand().stream()
                .filter(c -> c.getTemplate().isBasicPokemon()).findFirst().orElseThrow();
        CardInstance bobCharmander = board.getPlayer2().getHand().stream()
                .filter(c -> c.getTemplate().isBasicPokemon()).findFirst().orElseThrow();

        facade.selectActivePokemon(board, "player-1", alicePikachu.getInstanceId());
        facade.selectActivePokemon(board, "player-2", bobCharmander.getInstanceId());

        // Put some damage counters on Pikachu to test potion healing (Potion heals 30 damage / 3 counters)
        alicePikachu.addDamageCounters(4); // 40 damage
        assertEquals(4, alicePikachu.getDamageCounters());

        // Place a trainer card (Potion) in Alice's hand
        CardInstance potion = new CardInstance("item-potion", potionTemplate);
        board.getPlayer1().getHand().add(potion);

        // Play the Trainer card Potion on Pikachu
        facade.playTrainerCard(board, "player-1", potion.getInstanceId(), alicePikachu.getInstanceId());

        // Pikachu damage counters should be reduced by 3 (30 damage healed, so 4 - 3 = 1 counter remaining)
        assertEquals(1, alicePikachu.getDamageCounters());

        // The trainer card should be removed from hand and added to discard pile
        assertFalse(board.getPlayer1().getHand().contains(potion));
        assertTrue(board.getPlayer1().getDiscardPile().contains(potion));
    }

    @Test
    void testMegaEvolutionRules() {
        // Setup template for Pikachu-EX (Basic, EX)
        CardTemplate pikachuExTemplate = new CardTemplate(
                "xy1-ex", "Pikachu-EX", CardType.POKEMON, List.of("Basic", "EX"),
                180, List.of(EnergyType.LIGHTNING), EnergyType.FIGHTING, 2,
                null, 0, null, null, null, "");

        // Setup template for M Raichu-EX (MEGA, Stage 1, Evolves from Pikachu-EX)
        CardTemplate megaRaichuTemplate = new CardTemplate(
                "xy1-mega", "M Raichu-EX", CardType.POKEMON, List.of("Stage 1", "MEGA", "Evolves from Pikachu-EX"),
                240, List.of(EnergyType.LIGHTNING), EnergyType.FIGHTING, 2,
                null, 0, null, null, null, "");

        // Bob has normal Pikachu, Alice has Pikachu-EX and M Raichu-EX
        List<CardInstance> aliceDeck = createDeck(pikachuExTemplate, 59);
        List<CardInstance> bobDeck = createDeck(charmanderTemplate, 60);

        facade.setupMatch(board, aliceDeck, bobDeck);

        CardInstance alicePikaEx = board.getPlayer1().getHand().stream()
                .filter(c -> c.getTemplate().name().equals("Pikachu-EX")).findFirst().orElseThrow();
        CardInstance bobCharmander = board.getPlayer2().getHand().stream().findFirst().orElseThrow();

        facade.selectActivePokemon(board, "player-1", alicePikaEx.getInstanceId());
        facade.selectActivePokemon(board, "player-2", bobCharmander.getInstanceId());

        // Place Mega card in hand and force turn pass so we can evolve next turn (avoid Turn 1 block)
        CardInstance megaRaichu = new CardInstance("mega-raichu", megaRaichuTemplate);
        board.getPlayer1().getHand().add(megaRaichu);

        // Turn swaps to player 2 (Bob)
        facade.endTurn(board, "player-1");
        // Turn swaps back to player 1 (Alice)
        facade.endTurn(board, "player-2");

        // Alice evolves Pikachu-EX to M Raichu-EX!
        facade.evolvePokemon(board, "player-1", alicePikaEx.getInstanceId(), megaRaichu.getInstanceId());

        // Verify that Active pokemon evolved to M Raichu-EX
        assertEquals("M Raichu-EX", board.getPlayer1().getActivePokemon().getTemplate().name());
        
        // Evolving to Mega MUST immediately swap turn ownership to Player 2 (Bob)!
        assertEquals("player-2", board.getCurrentTurnOwnerId());

        // Check Victory prize cards: a Mega KO should award 2 Prize cards instead of 1
        VictoryConditionChecker checker = new VictoryConditionChecker();
        CardInstance activeMega = board.getPlayer1().getActivePokemon();
        
        // Give 24 damage counters (240 damage) to M Raichu-EX (KO)
        activeMega.setDamageCounters(24);
        
        int initialPrizes = board.getPlayer2().getPrizeCards().size(); // 6
        checker.checkBoardKnockouts(board);

        // Bob should have drawn 2 Prize cards (remaining: 4)
        assertEquals(initialPrizes - 2, board.getPlayer2().getPrizeCards().size());
    }

    @Test
    void testMatchLogging() {
        // Setup simple decks with basic Pokemon
        List<CardInstance> aliceDeck = createDeck(pikachuTemplate, 50);
        List<CardInstance> bobDeck = createDeck(charmanderTemplate, 50);

        facade.setupMatch(board, aliceDeck, bobDeck);

        // Verify setup log
        assertTrue(board.getLogs().stream().anyMatch(l -> l.contains("Combate Preparado")));

        CardInstance alicePikachu = board.getPlayer1().getHand().stream().findFirst().orElseThrow();
        CardInstance bobCharmander = board.getPlayer2().getHand().stream().findFirst().orElseThrow();

        facade.selectActivePokemon(board, "player-1", alicePikachu.getInstanceId());
        facade.selectActivePokemon(board, "player-2", bobCharmander.getInstanceId());

        // Verify active Pokemon selection log
        assertTrue(board.getLogs().stream().anyMatch(l -> l.contains("Alice colocó a Pikachu como su Pokémon Activo inicial")));
        assertTrue(board.getLogs().stream().anyMatch(l -> l.contains("Comienza el Turno 1 de Alice")));

        // Attach energy
        CardInstance grassEnergy = new CardInstance("energy-grass-test", energyTemplateGrass);
        board.getPlayer1().getHand().add(grassEnergy);
        facade.attachEnergy(board, "player-1", grassEnergy.getInstanceId(), alicePikachu.getInstanceId());

        assertTrue(board.getLogs().stream().anyMatch(l -> l.contains("Alice unió una Energía Grass Energy a Pikachu")));

        // Play potion
        alicePikachu.addDamageCounters(4);
        CardInstance potion = new CardInstance("item-potion-test", potionTemplate);
        board.getPlayer1().getHand().add(potion);
        facade.playTrainerCard(board, "player-1", potion.getInstanceId(), alicePikachu.getInstanceId());

        assertTrue(board.getLogs().stream().anyMatch(l -> l.contains("Alice jugó Poción y curó 30 puntos de daño a Pikachu")));
    }

    @Test
    void testSelectActivePokemonFromBenchOnKnockout() {
        // Setup a board in ACTIVE state
        board.setStatus(GameStatus.ACTIVE);

        PlayerState alice = board.getPlayer1();

        // 1. Give Alice an active pokemon (which will be knocked out)
        CardInstance activePika = new CardInstance("active-pika", pikachuTemplate);
        alice.setActivePokemon(activePika);

        // 2. Put an evolved Raichu on Alice's bench
        CardInstance benchRaichu = new CardInstance("bench-raichu", raichuTemplate);
        alice.getBench().add(benchRaichu);

        assertEquals(1, alice.getBench().size());
        assertNotNull(alice.getActivePokemon());

        // 3. Simulate a Knockout (set active pokemon to null)
        alice.setActivePokemon(null);

        // 4. Use selectActivePokemon to promote the bench Raichu (an evolution!) to active
        assertDoesNotThrow(() -> facade.selectActivePokemon(board, "player-1", "bench-raichu"));

        // 5. Verify the state changes
        assertEquals(0, alice.getBench().size());
        assertNotNull(alice.getActivePokemon());
        assertEquals("bench-raichu", alice.getActivePokemon().getInstanceId());
        assertEquals("Raichu", alice.getActivePokemon().getTemplate().name());

        // 6. Verify log entry was added
        assertTrue(board.getLogs().stream().anyMatch(l -> l.contains("Alice promovió a Raichu como su nuevo Pokémon Activo")));
    }

    @Test
    void testBotKnockoutActivePromotion() {
        // 1. Create a BotService with a mocked BotMemoryRepository
        com.team.pokemontcg.repository.BotMemoryRepository mockRepo = 
                org.mockito.Mockito.mock(com.team.pokemontcg.repository.BotMemoryRepository.class);
        BotService botService = new BotService(mockRepo);

        // 2. Set the board to ACTIVE status
        board.setStatus(GameStatus.ACTIVE);

        // 3. Configure player 2 (Bob) as the Bot
        PlayerState botPlayer = board.getPlayer2();
        String botPlayerId = "player-2";

        // 4. Give the bot player a null Active Pokémon
        botPlayer.setActivePokemon(null);

        // 5. Place a bench Pokémon for the bot
        CardInstance benchPika = new CardInstance("bot-bench-pika", pikachuTemplate);
        botPlayer.getBench().add(benchPika);

        // 6. Invoke computeNextAction for different difficulties
        // Easy difficulty
        GameActionRequest easyReq = botService.computeNextAction(board, botPlayerId, "EASY");
        assertNotNull(easyReq);
        assertEquals("SELECT_ACTIVE", easyReq.actionType());
        assertEquals("bot-bench-pika", easyReq.cardInstanceId());

        // Medium difficulty
        GameActionRequest mediumReq = botService.computeNextAction(board, botPlayerId, "MEDIUM");
        assertNotNull(mediumReq);
        assertEquals("SELECT_ACTIVE", mediumReq.actionType());
        assertEquals("bot-bench-pika", mediumReq.cardInstanceId());

        // Hard difficulty
        GameActionRequest hardReq = botService.computeNextAction(board, botPlayerId, "HARD");
        assertNotNull(hardReq);
        assertEquals("SELECT_ACTIVE", hardReq.actionType());
        assertEquals("bot-bench-pika", hardReq.cardInstanceId());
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
