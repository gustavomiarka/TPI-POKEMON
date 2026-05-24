package com.team.pokemontcg.engine.model;

import java.util.List;

/**
 * Immutable snapshot of the attack context used to evaluate attack conditions.
 * Passed to AttackCondition.test() predicates to determine if conditions are met.
 *
 * This snapshot is used during the attack pipeline to provide all necessary context
 * for evaluating conditional damage modifiers, status effects, and other attack properties.
 *
 * Example use:
 * if (condition.test(snapshot)) {
 *   // Condition is met, apply damage bonus
 * }
 */
public record AttackContextSnapshot(
    CardInstance attacker,
    CardInstance defender,
    int baseDamage,
    int currentCalculatedDamage,
    List<StatusEffect> defenderStatuses,
    boolean coinFlipResult,
    BoardState boardState
) {
    
    /**
     * Checks if defender has a specific status effect.
     * @param effect The status effect to check
     * @return true if defender has the status effect
     */
    public boolean defenderHasStatus(StatusEffect effect) {
        return defenderStatuses != null && defenderStatuses.contains(effect);
    }
    
    /**
     * Gets the defending Pokémon's primary energy type.
     * @return The defending Pokémon's first energy type, or null if not a Pokémon
     */
    public EnergyType getDefenderType() {
        if (defender == null || defender.getTemplate().types() == null || defender.getTemplate().types().isEmpty()) {
            return null;
        }
        return defender.getTemplate().types().get(0);
    }
    
    /**
     * Gets the attacking Pokémon's primary energy type.
     * @return The attacking Pokémon's first energy type, or null if not a Pokémon
     */
    public EnergyType getAttackerType() {
        if (attacker == null || attacker.getTemplate().types() == null || attacker.getTemplate().types().isEmpty()) {
            return null;
        }
        return attacker.getTemplate().types().get(0);
    }
}
