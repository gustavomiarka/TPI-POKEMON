package com.team.pokemontcg.dto;

import com.team.pokemontcg.engine.model.CardTemplate;
import java.util.List;

public record DeckResponse(
    String id,
    String userId,
    String name,
    List<CardTemplate> cards,
    boolean isValid,
    List<String> validationErrors
) {}
