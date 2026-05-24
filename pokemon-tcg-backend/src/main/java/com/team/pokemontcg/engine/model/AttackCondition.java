package com.team.pokemontcg.engine.model;

import java.util.function.Predicate;

/**
 * Represents a conditional modifier to attack damage.
 * Used to store parsed attack conditions like "If defending Pokémon is Grass, +20 damage".
 *
 * Examples:
 * - Grass-type opponent: description="If defending is Grass", damageBonus=20
 * - Coin flip required: description="Flip a coin. If heads, 20 more damage", damageBonus=20, coinFlipRequired=true
 * - Apply status effect: description="Paralyze the opponent", statusEffect="PARALYZED"
 */
public record AttackCondition(
    String description,
    @com.fasterxml.jackson.annotation.JsonIgnore
    Predicate<AttackContextSnapshot> test,
    int damageBonus,
    String statusEffect
) {
    
    /**
     * Validates that this condition can be evaluated against the provided context.
     * @param context The attack context snapshot
     * @return true if the condition test passes, false otherwise
     */
    public boolean isMet(AttackContextSnapshot context) {
        return test.test(context);
    }
    
    /**
     * Gets the damage modifier if condition is met.
     * @param context The attack context snapshot
     * @return damageBonus if condition is met, 0 otherwise
     */
    public int getAppliedDamageBonus(AttackContextSnapshot context) {
        return isMet(context) ? damageBonus : 0;
    }
}
