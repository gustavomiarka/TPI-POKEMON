package com.team.pokemontcg.dto;

public record ChatMessage(
    String gameId,
    String sender,
    String message,
    long timestamp
) {}
