package com.team.pokemontcg.dto;

import jakarta.validation.constraints.NotBlank;

public record GameActionRequest(
    @NotBlank(message = "El tipo de acción es obligatorio")
    String actionType,

    @NotBlank(message = "El ID del jugador es obligatorio")
    String playerId,

    String cardInstanceId,
    String targetInstanceId,
    String attackName
) {}
