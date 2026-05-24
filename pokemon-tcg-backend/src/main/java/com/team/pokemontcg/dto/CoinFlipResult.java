package com.team.pokemontcg.dto;

/**
 * Data Transfer Object representing the result of a coin flip event.
 * Used by the frontend to trigger premium 3D coin animations.
 */
public record CoinFlipResult(
    String playerId,
    String reason, // "SLEEP_CHECK", "BURN_CHECK", "CONFUSION_CHECK", "ATTACK_EFFECT"
    boolean isHeads,
    long timestamp
) {}
