package com.team.pokemontcg.dto;

import java.time.LocalDateTime;

public record UserResponse(
    String id,
    String username,
    String theme,
    int wins,
    int losses,
    LocalDateTime createdAt
) {}
