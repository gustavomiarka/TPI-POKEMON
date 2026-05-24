package com.team.pokemontcg.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record DeckRequest(
    @NotBlank(message = "El nombre del mazo es obligatorio")
    String name,

    @NotBlank(message = "El ID de usuario es obligatorio")
    String userId,

    @NotEmpty(message = "El mazo debe contener una lista de cartas")
    List<String> cardIds
) {}
