package com.team.pokemontcg.engine;

import com.team.pokemontcg.engine.model.*;

import java.util.List;

/**
 * DamageCalculator implements the official Pokémon TCG 7-step damage calculation pipeline.
 * It strictly processes attack damage with conditional modifiers, tool effects, weakness, and resistance.
 *
 * Damage calculation order (per official rules):
 * 1. Base damage from attack
 * 2. Attack conditions (e.g., "If defending is Grass, +20 damage")
 * 3. Attacker tool modifiers (e.g., +20 from Muscle Band)
 * 4. Weakness multiplier (e.g., ×2 if type matches)
 * 5. Resistance reduction (e.g., -20 from resistance)
 * 6. Defender tool modifiers (e.g., -20 from Hard Charm)
 * 7. Final minimum 0 constraint
 */
public class DamageCalculator {

    /**
     * Calculates the final damage output applied to the defender Pokémon based on game rules.
     * This version includes support for attack conditions and full game context.
     *
     * @param attacker   The active Pokémon initiating the attack.
     * @param defender   The opponent's active Pokémon receiving the attack.
     * @param attack     The attack being used, including conditions and effects.
     * @param boardState The current board state with defender status effects.
     * @return The final damage value as an integer (minimum 0).
     */
    public int calculateDamage(CardInstance attacker, CardInstance defender, Attack attack, BoardState boardState) {
        if (attack.baseDamage() <= 0) {
            return 0;
        }

        // Step 1: Base Damage
        int damage = attack.baseDamage();

        // Step 2: Apply Attack Conditions (e.g., "If defending is Grass, +20 damage")
        damage = applyAttackConditions(damage, attacker, defender, attack, boardState);

        // Step 3: Apply Attacker Tool Modifiers
        damage = applyAttackerToolModifiers(damage, attacker);

        // Step 4: Apply Weakness (Multiplies by 2 if matching defender's weaknessType)
        damage = applyWeakness(damage, attacker, defender, boardState);

        // Step 5: Apply Resistance (Subtracts value if matching defender's resistanceType)
        damage = applyResistance(damage, attacker, defender);

        // Step 6: Apply Defender Tool Modifiers (e.g., -20 from Hard Charm)
        damage = applyDefenderToolModifiers(damage, defender);

        // Step 7: Ensure minimum damage is 0
        return Math.max(0, damage);
    }

    /**
     * Evaluates attack conditions and applies applicable damage bonuses.
     * Creates a snapshot of the current attack context for condition predicates.
     */
    private int applyAttackConditions(int baseDamage, CardInstance attacker, CardInstance defender, 
                                     Attack attack, BoardState boardState) {
        if (attack.conditions() == null || attack.conditions().isEmpty()) {
            return baseDamage;
        }

        // Create context snapshot for evaluating conditions
        List<StatusEffect> defenderStatuses = defender.getActiveEffects().keySet().stream().toList();
        boolean coinFlipResult = true; // Default assume success; actual result should come from game state/request
        
        AttackContextSnapshot context = new AttackContextSnapshot(
            attacker,
            defender,
            attack.baseDamage(),
            baseDamage,
            defenderStatuses,
            coinFlipResult,
            boardState
        );

        // Apply all conditions that are met
        int totalBonus = 0;
        for (AttackCondition condition : attack.conditions()) {
            totalBonus += condition.getAppliedDamageBonus(context);
        }

        return baseDamage + totalBonus;
    }

    /**
     * Applies tool modifiers from attacker (e.g., Muscle Band +20 damage).
     */
    private int applyAttackerToolModifiers(int damage, CardInstance attacker) {
        if (attacker.getAttachedTool() != null) {
            String toolName = attacker.getAttachedTool().getTemplate().name().toLowerCase();
            
            // Muscle Band: +20 damage
            if (toolName.contains("muscle band")) {
                damage += 20;
            }
            // Additional tools can be added here
        }

        return damage;
    }

    /**
     * Applies weakness multiplier if attacker type matches defender's weakness.
     * Official rule: Weakness multiplies damage (typically by 2×).
     */
    private int applyWeakness(int damage, CardInstance attacker, CardInstance defender, BoardState boardState) {
        // Shadow Circle Check
        if (boardState != null && boardState.getActiveStadium() != null) {
            String stadiumId = boardState.getActiveStadium().getTemplate().trainerEffectStrategyId();
            if ("SHADOW_CIRCLE".equals(stadiumId)) {
                boolean hasDarkness = defender.getAttachedEnergies().stream()
                        .anyMatch(e -> e.getTemplate().types() != null && e.getTemplate().types().contains(EnergyType.DARKNESS));
                if (hasDarkness) {
                    // No weakness
                    return damage;
                }
            }
        }

        EnergyType weaknessType = defender.getTemplate().weaknessType();
        List<EnergyType> attackerTypes = attacker.getTemplate().types();
        
        if (weaknessType != null && attackerTypes != null && attackerTypes.contains(weaknessType)) {
            int multiplier = defender.getTemplate().weaknessMultiplier();
            if (multiplier > 1) {
                damage *= multiplier;
            }
        }

        return damage;
    }

    /**
     * Applies resistance reduction if attacker type matches defender's resistance.
     * Official rule: Resistance reduces damage (typically by 20).
     */
    private int applyResistance(int damage, CardInstance attacker, CardInstance defender) {
        EnergyType resistanceType = defender.getTemplate().resistanceType();
        List<EnergyType> attackerTypes = attacker.getTemplate().types();
        
        if (resistanceType != null && attackerTypes != null && attackerTypes.contains(resistanceType)) {
            int resistanceValue = defender.getTemplate().resistanceValue();
            damage += resistanceValue; // resistanceValue is typically -20
        }

        return Math.max(0, damage);
    }

    /**
     * Applies tool modifiers from defender (e.g., Hard Charm -20 damage taken).
     */
    private int applyDefenderToolModifiers(int damage, CardInstance defender) {
        if (defender.getAttachedTool() != null) {
            String toolName = defender.getAttachedTool().getTemplate().name().toLowerCase();
            
            // Hard Charm: -20 damage taken
            if (toolName.contains("hard charm")) {
                damage -= 20;
            }
            // Additional tools can be added here
        }

        return Math.max(0, damage);
    }

    /**
     * Legacy method for backwards compatibility.
     * Routes to new calculateDamage with minimal context.
     * @deprecated Use calculateDamage(attacker, defender, attack, boardState) instead
     */
    @Deprecated
    public int calculateDamage(CardInstance attacker, CardInstance defender, int baseDamage) {
        // Create a minimal Attack object for backwards compatibility
        Attack minimalAttack = Attack.of("Unknown", List.of(), baseDamage, "", "");
        return calculateDamage(attacker, defender, minimalAttack, null);
    }
}

