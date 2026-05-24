package com.team.pokemontcg.engine.trainer;

import com.team.pokemontcg.engine.CoinService;
import com.team.pokemontcg.engine.GameEngineFacadeImpl;
import com.team.pokemontcg.engine.SecureRandomCoinService;
import com.team.pokemontcg.engine.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;


import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * BDD unit tests checking all 5 Trainer Card Strategies:
 * Potion, Switch, Full Heal, Professor's Letter, and Tierno.
 *
 * Implemented in English as per academic clean code rules.
 */
class TrainerCardEffectTests {

    private TrainerEffectRegistry registry;
    private GameEngineFacadeImpl gameFacade;
    private BoardState board;
    
    // Card Templates
    private CardTemplate pikachuTemplate;
    private CardTemplate basicEnergyTemplate;
    private CardTemplate potionTemplate;
    private CardTemplate switchTemplate;
    private CardTemplate fullHealTemplate;
    private CardTemplate professorsLetterTemplate;
    private CardTemplate tiernoTemplate;

    @BeforeEach
    void setUp() {
        // Initialize the strategy registry with all five strategies
        List<TrainerEffectHandler> handlers = List.of(
            new PotionEffectHandler(),
            new SwitchEffectHandler(),
            new FullHealEffectHandler(),
            new ProfessorsLetterEffectHandler(),
            new TiernoEffectHandler()
        );
        registry = new TrainerEffectRegistry(handlers);
        registry.init();

        CoinService coinService = new SecureRandomCoinService();
        gameFacade = new GameEngineFacadeImpl(coinService, registry);

        // Setup Player states and Board
        PlayerState p1 = new PlayerState("player-1", "Alice");
        PlayerState p2 = new PlayerState("player-2", "Bob");
        board = new BoardState("match-1", p1, p2);
        board.setCurrentTurnOwnerId("player-1");
        board.setPhase(TurnPhase.MAIN);

        // Pikachu
        pikachuTemplate = new CardTemplate(
            "xy1-42", "Pikachu", CardType.POKEMON, List.of("Basic"),
            60, List.of(EnergyType.LIGHTNING), EnergyType.FIGHTING, 2,
            null, 0, List.of(new EnergyCost(EnergyType.COLORLESS, 1)),
            Collections.emptyList(), null, "pikachu.png"
        );

        // Lightning Energy (Basic Energy)
        basicEnergyTemplate = new CardTemplate(
            "xy1-energy", "Lightning Energy", CardType.ENERGY, List.of("Basic"),
            0, List.of(EnergyType.LIGHTNING), null, 0, null, 0, null, null, null, "lightning.png"
        );

        // Potion
        potionTemplate = new CardTemplate(
            "potion-id", "Potion", CardType.TRAINER, List.of("Item"),
            0, null, null, 0, null, 0, null, null, "POTION", "potion.png"
        );

        // Switch
        switchTemplate = new CardTemplate(
            "switch-id", "Switch", CardType.TRAINER, List.of("Item"),
            0, null, null, 0, null, 0, null, null, "SWITCH", "switch.png"
        );

        // Full Heal
        fullHealTemplate = new CardTemplate(
            "full-heal-id", "Full Heal", CardType.TRAINER, List.of("Item"),
            0, null, null, 0, null, 0, null, null, "FULL_HEAL", "full_heal.png"
        );

        // Professor's Letter
        professorsLetterTemplate = new CardTemplate(
            "letter-id", "Professor's Letter", CardType.TRAINER, List.of("Item"),
            0, null, null, 0, null, 0, null, null, "PROFESSOR_LETTER", "letter.png"
        );

        // Tierno
        tiernoTemplate = new CardTemplate(
            "tierno-id", "Tierno", CardType.TRAINER, List.of("Supporter"),
            0, null, null, 0, null, 0, null, null, "TIERNO", "tierno.png"
        );
    }

    @Test
    void testPotion_HealsTargetInPlay() {
        // GIVEN: Alice has an Active Pikachu with 4 damage counters (40 damage)
        PlayerState p1 = board.getPlayer1();
        CardInstance active = new CardInstance("active-pika", pikachuTemplate);
        active.addDamageCounters(4);
        p1.setActivePokemon(active);

        // Add Potion to hand
        CardInstance potionCard = new CardInstance("potion-inst", potionTemplate);
        p1.getHand().add(potionCard);

        // WHEN: Alice plays Potion targeting her active Pikachu
        gameFacade.playTrainerCard(board, "player-1", "potion-inst", "active-pika");

        // THEN: Active Pikachu should have 4 - 3 = 1 damage counter remaining
        assertEquals(1, active.getDamageCounters());
        // Potion card should be in the discard pile, not in hand
        assertFalse(p1.getHand().contains(potionCard));
        assertTrue(p1.getDiscardPile().contains(potionCard));
    }

    @Test
    void testSwitch_SwapsActiveWithBenchedAndClearsStatus() {
        // GIVEN: Alice has active Pikachu (Asleep) and a benched Pikachu
        PlayerState p1 = board.getPlayer1();
        CardInstance active = new CardInstance("active-pika", pikachuTemplate);
        active.applyStatus(StatusEffect.SLEEP);
        p1.setActivePokemon(active);

        CardInstance benchPika = new CardInstance("bench-pika", pikachuTemplate);
        p1.getBench().add(benchPika);

        // Add Switch to hand
        CardInstance switchCard = new CardInstance("switch-inst", switchTemplate);
        p1.getHand().add(switchCard);

        // WHEN: Alice plays Switch targeting her benched Pikachu
        gameFacade.playTrainerCard(board, "player-1", "switch-inst", "bench-pika");

        // THEN: Active Pokémon should now be benchPika, and old active should be benched with SLEEP removed
        assertEquals(benchPika, p1.getActivePokemon());
        assertTrue(p1.getBench().contains(active));
        assertFalse(active.hasStatus(StatusEffect.SLEEP), "Special conditions should be removed when retreating to bench");
        assertTrue(p1.getDiscardPile().contains(switchCard));
    }

    @Test
    void testFullHeal_ClearsSpecialConditionsAndHeals60() {
        // GIVEN: Alice has active Pikachu with Confused status and 5 damage counters (50 damage)
        PlayerState p1 = board.getPlayer1();
        CardInstance active = new CardInstance("active-pika", pikachuTemplate);
        active.applyStatus(StatusEffect.CONFUSION);
        active.addDamageCounters(5);
        p1.setActivePokemon(active);

        // Add Full Heal to hand
        CardInstance healCard = new CardInstance("heal-inst", fullHealTemplate);
        p1.getHand().add(healCard);

        // WHEN: Alice plays Full Heal
        gameFacade.playTrainerCard(board, "player-1", "heal-inst", null);

        // THEN: Active Pikachu should have 0 damage counters and no status effects
        assertEquals(0, active.getDamageCounters());
        assertFalse(active.hasStatus(StatusEffect.CONFUSION));
        assertTrue(p1.getDiscardPile().contains(healCard));
    }

    @Test
    void testProfessorsLetter_SearchesDeckForBasicEnergies() {
        // GIVEN: Alice has 3 cards in her deck (2 Lightning Energy, 1 Pikachu)
        PlayerState p1 = board.getPlayer1();
        CardInstance energy1 = new CardInstance("e1", basicEnergyTemplate);
        CardInstance energy2 = new CardInstance("e2", basicEnergyTemplate);
        CardInstance deckPika = new CardInstance("dp", pikachuTemplate);
        p1.getDeck().add(energy1);
        p1.getDeck().add(energy2);
        p1.getDeck().add(deckPika);

        // Add Professor's Letter to hand
        CardInstance letterCard = new CardInstance("letter-inst", professorsLetterTemplate);
        p1.getHand().add(letterCard);

        // WHEN: Alice plays Professor's Letter
        gameFacade.playTrainerCard(board, "player-1", "letter-inst", null);

        // THEN: Hand should now contain the two energy cards, and deck should contain only Pikachu
        assertTrue(p1.getHand().contains(energy1));
        assertTrue(p1.getHand().contains(energy2));
        assertEquals(1, p1.getDeck().size());
        assertEquals(deckPika, p1.getDeck().get(0));
        assertTrue(p1.getDiscardPile().contains(letterCard));
    }

    @Test
    void testTierno_Draws3Cards() {
        // GIVEN: Alice has 5 cards in her deck
        PlayerState p1 = board.getPlayer1();
        for (int i = 0; i < 5; i++) {
            p1.getDeck().add(new CardInstance("deck-" + i, pikachuTemplate));
        }

        // Add Tierno to hand
        CardInstance tiernoCard = new CardInstance("tierno-inst", tiernoTemplate);
        p1.getHand().add(tiernoCard);

        int initialHandSize = p1.getHand().size(); // includes Tierno

        // WHEN: Alice plays Tierno
        gameFacade.playTrainerCard(board, "player-1", "tierno-inst", null);

        // THEN: Alice should have drawn 3 cards.
        // Hand size = initialHandSize - 1 (Tierno played) + 3 (cards drawn)
        assertEquals(initialHandSize - 1 + 3, p1.getHand().size());
        assertEquals(2, p1.getDeck().size());
        assertTrue(p1.getDiscardPile().contains(tiernoCard));
    }

    @Test
    void testPotionEffectHandler_edgeCases() {
        PotionEffectHandler handler = new PotionEffectHandler();
        assertEquals("POTION", handler.getStrategyId());
        assertEquals("Heal 30 damage from 1 of your Pokémon.", handler.getEffectDescription());

        PlayerState player = new PlayerState("player-1", "Alice");
        
        // 1. canApply when active is null
        assertFalse(handler.canApply(player));

        // 2. canApply when active has 0 damage
        CardInstance active = new CardInstance("active-pika", pikachuTemplate);
        player.setActivePokemon(active);
        assertFalse(handler.canApply(player));

        // 3. canApply when active has damage
        active.addDamageCounters(2);
        assertTrue(handler.canApply(player));

        // 4. canApply when active has 0 damage but bench has damage
        active.setDamageCounters(0);
        assertFalse(handler.canApply(player));
        CardInstance bench = new CardInstance("bench-pika", pikachuTemplate);
        bench.addDamageCounters(1);
        player.getBench().add(bench);
        assertTrue(handler.canApply(player));

        // 5. apply with empty target ID -> throws IllegalArgumentException
        assertThrows(IllegalArgumentException.class, () -> handler.apply(board, player, Optional.empty()));

        // 6. apply with non-existent target ID -> throws IllegalArgumentException
        assertThrows(IllegalArgumentException.class, () -> handler.apply(board, player, Optional.of("non-existent")));
    }

    @Test
    void testSwitchEffectHandler_edgeCases() {
        SwitchEffectHandler handler = new SwitchEffectHandler();
        assertEquals("SWITCH", handler.getStrategyId());
        assertEquals("Switch your Active Pokémon with 1 of your benched Pokémon.", handler.getEffectDescription());

        PlayerState player = new PlayerState("player-1", "Alice");
        
        // 1. canApply when active is null and bench is empty
        assertFalse(handler.canApply(player));

        // 2. canApply when active is present but bench is empty
        CardInstance active = new CardInstance("active-pika", pikachuTemplate);
        player.setActivePokemon(active);
        assertFalse(handler.canApply(player));

        // 3. canApply when active is present and bench is present
        CardInstance bench = new CardInstance("bench-pika", pikachuTemplate);
        player.getBench().add(bench);
        assertTrue(handler.canApply(player));

        // 4. apply with empty target ID -> throws IllegalArgumentException
        assertThrows(IllegalArgumentException.class, () -> handler.apply(board, player, Optional.empty()));

        // 5. apply with non-existent bench ID -> throws IllegalArgumentException
        assertThrows(IllegalArgumentException.class, () -> handler.apply(board, player, Optional.of("non-existent")));

        // 6. apply when active is null (but target bench is found)
        player.setActivePokemon(null);
        handler.apply(board, player, Optional.of("bench-pika"));
        assertEquals(bench, player.getActivePokemon());
        assertTrue(player.getBench().isEmpty());
    }

    @Test
    void testFullHealEffectHandler_edgeCases() {
        FullHealEffectHandler handler = new FullHealEffectHandler();
        assertEquals("FULL_HEAL", handler.getStrategyId());
        assertEquals("Remove all Special Conditions from your Active Pokémon and heal 60 damage from it.", handler.getEffectDescription());

        PlayerState player = new PlayerState("player-1", "Alice");

        // 1. canApply when active is null
        assertFalse(handler.canApply(player));

        // 2. canApply when active is healthy
        CardInstance active = new CardInstance("active-pika", pikachuTemplate);
        player.setActivePokemon(active);
        assertFalse(handler.canApply(player));

        // 3. canApply when active has status only
        active.applyStatus(StatusEffect.POISON);
        assertTrue(handler.canApply(player));

        // 4. canApply when active has damage only
        active.clearAllStatus();
        active.addDamageCounters(1);
        assertTrue(handler.canApply(player));

        // 5. apply when active is null -> throws IllegalStateException
        player.setActivePokemon(null);
        assertThrows(IllegalStateException.class, () -> handler.apply(board, player, Optional.empty()));
    }

    @Test
    void testTiernoEffectHandler_edgeCases() {
        TiernoEffectHandler handler = new TiernoEffectHandler();
        assertEquals("TIERNO", handler.getStrategyId());
        assertEquals("Draw 3 cards.", handler.getEffectDescription());

        PlayerState player = new PlayerState("player-1", "Alice");

        // 1. canApply when deck is empty
        assertFalse(handler.canApply(player));

        // 2. canApply when deck has cards
        player.getDeck().add(new CardInstance("deck-card", pikachuTemplate));
        assertTrue(handler.canApply(player));

        // 3. apply when deck is empty -> throws IllegalStateException
        player.getDeck().clear();
        assertThrows(IllegalStateException.class, () -> handler.apply(board, player, Optional.empty()));
    }

    @Test
    void testProfessorsLetterEffectHandler_edgeCases() {
        ProfessorsLetterEffectHandler handler = new ProfessorsLetterEffectHandler();
        assertEquals("PROFESSOR_LETTER", handler.getStrategyId());
        assertEquals("Search your deck for up to 2 basic Energy cards, put them in your hand, and shuffle your deck.", handler.getEffectDescription());

        PlayerState player = new PlayerState("player-1", "Alice");

        // 1. canApply when deck is empty
        assertFalse(handler.canApply(player));

        // 2. canApply when deck has cards
        player.getDeck().add(new CardInstance("deck-card", pikachuTemplate));
        assertTrue(handler.canApply(player));

        // 3. apply when deck has only 1 basic energy card
        player.getDeck().clear();
        CardInstance energy1 = new CardInstance("energy1", basicEnergyTemplate);
        CardInstance pikaCard = new CardInstance("pika", pikachuTemplate);
        player.getDeck().add(energy1);
        player.getDeck().add(pikaCard);

        handler.apply(board, player, Optional.empty());
        assertTrue(player.getHand().contains(energy1));
        assertFalse(player.getHand().contains(pikaCard));
        assertEquals(1, player.getDeck().size());
        assertEquals(pikaCard, player.getDeck().get(0));
    }
}
