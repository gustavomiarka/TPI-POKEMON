package com.team.pokemontcg.dto;

public record AuthResponse(
    UserResponse user,
    String token
) {}
