package com.team.pokemontcg.engine.model;

import java.util.List;
import java.util.Collections;

/**
 * Immutable record representing a Pokémon attack.
 * Contains all attack properties including damage, cost, effects, and conditional modifiers.
 *
 * Fields:
 * - name: Attack name (e.g., "Leaf Munch")
 * - cost: Energy cost required to use this attack
 * - baseDamage: Base damage before modifiers
 * - text: Full attack text (used for description and condition parsing)
 * - effectStrategyId: Strategy ID for special attack effects
 * - conditions: Parsed attack conditions (e.g., "If defending is Grass, +20 damage")
 */
public record Attack(
    String name,
    List<EnergyCost> cost,
    int baseDamage,
    String text,
    String effectStrategyId,
    List<AttackCondition> conditions
) {
    /**
     * Creates an Attack with empty conditions list for backwards compatibility.
     * Can be used during transition period while condition parsing is being implemented.
     */
    public static Attack of(
        String name,
        List<EnergyCost> cost,
        int baseDamage,
        String text,
        String effectStrategyId
    ) {
        return new Attack(name, cost, baseDamage, text, effectStrategyId, Collections.emptyList());
    }
}
