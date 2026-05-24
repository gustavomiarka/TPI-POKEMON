package com.team.pokemontcg.engine.model;

/**
 * Enum representing different damage modifiers applied during attack resolution.
 * Used to track and apply damage modifications from tools and special conditions.
 *
 * Modifiers are applied in this order (per official Pokémon TCG rules):
 * 1. Base damage from attack
 * 2. Damage modifiers from tools (Muscle Band, Hard Charm, etc.)
 * 3. Weakness/Resistance
 * 4. Special effects (status conditions, etc.)
 */
public enum DamageModifier {
    /**
     * Muscle Band: Attacker's attacks do 20 more damage.
     * Applied to attacker's tool.
     */
    MUSCLE_BAND(20, "Attacker's Tool"),
    
    /**
     * Hard Charm: Defending Pokémon takes 20 less damage.
     * Applied to defender's tool.
     */
    HARD_CHARM(-20, "Defender's Tool"),
    
    /**
     * Weakness: Damage is doubled (2x multiplier).
     * Applied when attacker type has weakness on defender.
     */
    WEAKNESS_DOUBLE(2, "Type Weakness"),
    
    /**
     * Resistance: Reduce damage by 20.
     * Applied when attacker type has resistance on defender.
     */
    RESISTANCE_MINUS(-20, "Type Resistance");
    
    private final int value;
    private final String description;
    
    DamageModifier(int value, String description) {
        this.value = value;
        this.description = description;
    }
    
    /**
     * Gets the numeric value of this modifier.
     * For multipliers like WEAKNESS_DOUBLE, returns 2.
     * For reductions like HARD_CHARM, returns -20.
     * @return The modifier value
     */
    public int getValue() {
        return value;
    }
    
    /**
     * Gets a human-readable description of when this modifier applies.
     * @return The description
     */
    public String getDescription() {
        return description;
    }
    
    /**
     * Checks if this is a multiplier-based modifier (Weakness).
     * @return true if multiplier, false if additive
     */
    public boolean isMultiplier() {
        return this == WEAKNESS_DOUBLE;
    }
}
