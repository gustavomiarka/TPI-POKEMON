package com.team.pokemontcg.engine.trainer;

import com.team.pokemontcg.engine.model.PlayerState;

/**
 * Interface for handling trainer card effects.
 * Each trainer card type (Potion, Switch, Tierno, etc.) implements this interface
 * to define its specific effect on the game state.
 *
 * This pattern allows dynamic registration of trainer handlers without modifying
 * the GameEngineFacade. Follows Strategy + Registry pattern for extensibility.
 *
 * Example implementers:
 * - PotionEffect: Heal active Pokémon by 30 HP
 * - SwitchEffect: Switch active Pokémon with benched Pokémon
 * - TiernoEffect: Draw 2 cards
 * - FullHealEffect: Remove all status effects from active Pokémon
 */
public interface TrainerEffectHandler {
    
    /**
     * Gets the unique strategy ID for this trainer card.
     * Used as key in the TrainerEffectRegistry.
     * Examples: "POTION", "SWITCH_POKEMON", "TIERNO", "FULL_HEAL"
     * @return The strategy ID
     */
    String getStrategyId();
    
    /**
     * Checks if this trainer card can be played in the current game state.
     * Allows handlers to validate preconditions before application.
     *
     * Examples:
     * - Switch: Can only be played if there's a benched Pokémon to switch to
     * - Potion: Can only be played if active Pokémon has damage
     * - Tierno: Always playable
     *
     * @param currentState The current player state
     * @return true if this trainer can be played, false otherwise
     */
    boolean canApply(PlayerState currentState);
    
    /**
     * Applies the trainer effect to the game state.
     * This method modifies the player's game state according to the trainer's rules.
     * MUST NOT modify opponent's state directly; changes should be observable through game flow.
     *
     * @param currentState The current player state to be modified
     * @param targetPokemonId The optional ID of a targeted Pokemon in play
     * @return The updated player state after applying the trainer effect
     * @throws IllegalStateException if the trainer cannot be applied
     */
    PlayerState apply(com.team.pokemontcg.engine.model.BoardState boardState, PlayerState currentState, java.util.Optional<String> targetPokemonId) throws IllegalStateException;
    
    /**
     * Gets a human-readable description of this trainer's effect.
     * Used for UI display and logging.
     * Example: "Heal your active Pokémon by 30 HP"
     * @return The effect description
     */
    String getEffectDescription();
}
