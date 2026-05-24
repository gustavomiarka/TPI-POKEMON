package com.team.pokemontcg.engine;

import com.team.pokemontcg.engine.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * BDD unit tests checking conditional attack damage logic, particularly
 * Weedle's "Leaf Munch" (+20 bonus if defending Pokémon is Grass) vs different defender types.
 *
 * Implemented in English as per academic clean code rules.
 */
class DetailedConditionalAttackTests {

    private DamageCalculator damageCalculator;
    
    private CardTemplate weedleTemplate;
    private CardTemplate bulbasaurTemplate;
    private CardTemplate charmanderTemplate;

    @BeforeEach
    void setUp() {
        damageCalculator = new DamageCalculator();

        // 1. Create Weedle with the "Leaf Munch" attack (10 base damage + grass condition)
        String attackDesc = "If defending Pokémon is Grass, this attack does 20 more damage";
        List<AttackCondition> parsedConditions = AttackConditionParser.parseConditions(attackDesc);
        
        Attack leafMunch = new Attack(
            "Leaf Munch",
            List.of(new EnergyCost(EnergyType.COLORLESS, 1)),
            10,
            attackDesc,
            null,
            parsedConditions
        );

        weedleTemplate = new CardTemplate(
            "xy1-5", "Weedle", CardType.POKEMON, List.of("Basic"),
            40, List.of(EnergyType.GRASS), EnergyType.FIRE, 2,
            null, 0, List.of(new EnergyCost(EnergyType.COLORLESS, 1)),
            List.of(leafMunch), null, "weedle.png"
        );

        // 2. Create Bulbasaur (Grass type)
        bulbasaurTemplate = new CardTemplate(
            "xy1-1", "Bulbasaur", CardType.POKEMON, List.of("Basic"),
            60, List.of(EnergyType.GRASS), EnergyType.FIRE, 2,
            null, 0, List.of(new EnergyCost(EnergyType.COLORLESS, 1)),
            Collections.emptyList(), null, "bulbasaur.png"
        );

        // 3. Create Charmander (Fire type)
        charmanderTemplate = new CardTemplate(
            "xy1-3", "Charmander", CardType.POKEMON, List.of("Basic"),
            60, List.of(EnergyType.FIRE), EnergyType.WATER, 2,
            null, 0, List.of(new EnergyCost(EnergyType.COLORLESS, 1)),
            Collections.emptyList(), null, "charmander.png"
        );
    }

    @Test
    void givenWeedleAttackingBulbasaur_whenCalculatingDamage_thenApplyGrassBonus() {
        // GIVEN
        CardInstance attacker = new CardInstance("weedle-id", weedleTemplate);
        CardInstance defender = new CardInstance("bulbasaur-id", bulbasaurTemplate);
        Attack attack = weedleTemplate.attacks().get(0);
        BoardState board = createDummyBoard();

        // WHEN
        int calculatedDamage = damageCalculator.calculateDamage(attacker, defender, attack, board);

        // THEN
        // Base damage (10) + Grass defending bonus (20) = 30
        assertEquals(30, calculatedDamage, "Damage should include +20 bonus when defender is Grass");
    }

    @Test
    void givenWeedleAttackingCharmander_whenCalculatingDamage_thenNoBonusApplied() {
        // GIVEN
        CardInstance attacker = new CardInstance("weedle-id", weedleTemplate);
        CardInstance defender = new CardInstance("charmander-id", charmanderTemplate);
        Attack attack = weedleTemplate.attacks().get(0);
        BoardState board = createDummyBoard();

        // WHEN
        int calculatedDamage = damageCalculator.calculateDamage(attacker, defender, attack, board);

        // THEN
        // Base damage (10) only (no Grass bonus, and weakness/resistance doesn't apply since Weedle is Grass and Charmander is weak to Water)
        assertEquals(10, calculatedDamage, "Damage should not include Grass bonus when defender is Fire");
    }

    @Test
    void givenWeedleAttackDescription_whenParsingConditions_thenCorrectlyIdentifiedAsGrassBonus() {
        // GIVEN
        String attackDesc = "If defending Pokémon is Grass, this attack does 20 more damage";

        // WHEN
        List<AttackCondition> conditions = AttackConditionParser.parseConditions(attackDesc);

        // THEN
        assertEquals(1, conditions.size(), "Should have exactly one parsed condition");
        AttackCondition condition = conditions.get(0);
        assertEquals("If defending Pokémon is GRASS, +20 damage", condition.description());
        assertEquals(20, condition.damageBonus(), "Should parse the 20 damage bonus");
    }

    @Test
    void testAttackConditionParser_nullOrEmpty() {
        assertTrue(AttackConditionParser.parseConditions(null).isEmpty());
        assertTrue(AttackConditionParser.parseConditions("").isEmpty());
    }

    @Test
    void testAttackConditionParser_typeBonus_extractDamageBonus() {
        // This will trigger extractDamageBonus because group 2 (amount immediately after type check) is null
        String desc = "If defending Pokémon is Grass, this attack does additional damage. 30 more damage.";
        List<AttackCondition> conditions = AttackConditionParser.parseConditions(desc);
        assertEquals(1, conditions.size());
        assertEquals(30, conditions.get(0).damageBonus());
    }

    @Test
    void testAttackConditionParser_typeBonus_fallback() {
        // This will trigger the fallback to 20 since group 2 is null and extractDamageBonus returns 0
        String desc = "If defending Pokémon is Grass, this attack does damage.";
        List<AttackCondition> conditions = AttackConditionParser.parseConditions(desc);
        assertEquals(1, conditions.size());
        assertEquals(20, conditions.get(0).damageBonus());
    }

    @Test
    void testAttackConditionParser_statusEffects() {
        // Test all status effect extractions
        String text1 = "poisons the defending Pokémon";
        List<AttackCondition> conds1 = AttackConditionParser.parseConditions(text1);
        assertEquals(1, conds1.size());
        assertEquals("POISONED", conds1.get(0).statusEffect());
        assertTrue(conds1.get(0).test().test(null)); // status always true

        String text2 = "puts asleep the opponent's Pokémon";
        List<AttackCondition> conds2 = AttackConditionParser.parseConditions(text2);
        assertEquals(1, conds2.size());
        assertEquals("ASLEEP", conds2.get(0).statusEffect());

        String text3 = "put asleep the defending pokemon";
        List<AttackCondition> conds3 = AttackConditionParser.parseConditions(text3);
        assertEquals(1, conds3.size());
        assertEquals("ASLEEP", conds3.get(0).statusEffect());

        String text4 = "paralyzed the defending Pokémon";
        List<AttackCondition> conds4 = AttackConditionParser.parseConditions(text4);
        assertEquals(1, conds4.size());
        assertEquals("PARALYZED", conds4.get(0).statusEffect());

        String text5 = "confuses the defending Pokémon";
        List<AttackCondition> conds5 = AttackConditionParser.parseConditions(text5);
        assertEquals(1, conds5.size());
        assertEquals("CONFUSED", conds5.get(0).statusEffect());
    }

    @Test
    void testAttackConditionParser_coinFlip() {
        String text = "Flip a coin. If heads, this attack does 30 more damage.";
        List<AttackCondition> conds = AttackConditionParser.parseConditions(text);
        assertEquals(1, conds.size());
        assertEquals("Flip a coin. If heads, apply bonus damage", conds.get(0).description());
        assertEquals(30, conds.get(0).damageBonus());
        assertNull(conds.get(0).statusEffect());

        // Test the condition predicate using a mock snapshot
        AttackContextSnapshot headsSnapshot = new AttackContextSnapshot(null, null, 0, 0, null, true, null);
        AttackContextSnapshot tailsSnapshot = new AttackContextSnapshot(null, null, 0, 0, null, false, null);
        assertTrue(conds.get(0).test().test(headsSnapshot));
        assertFalse(conds.get(0).test().test(tailsSnapshot));
    }

    @Test
    void testAttackConditionParser_combination() {
        String text = "If defending Pokémon is Grass, this attack does 20 more damage. Flip a coin. If heads, poisons the defending Pokémon.";
        List<AttackCondition> conds = AttackConditionParser.parseConditions(text);
        // Type bonus, status effect, coin flip -> 3 conditions
        assertEquals(3, conds.size());
    }

    private BoardState createDummyBoard() {
        PlayerState p1 = new PlayerState("p1", "Player 1");
        PlayerState p2 = new PlayerState("p2", "Player 2");
        return new BoardState("dummy-match", p1, p2);
    }
}
