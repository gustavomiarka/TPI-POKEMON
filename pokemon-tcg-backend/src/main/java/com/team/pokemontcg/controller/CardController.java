package com.team.pokemontcg.controller;

import com.team.pokemontcg.engine.model.CardTemplate;
import com.team.pokemontcg.service.CardService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controller exposing REST endpoints for card template search and retrieval.
 * Provides capabilities to query the available cards of the Pokémon TCG (Set XY1).
 * Fully developed and documented in English as per rules.
 */
@RestController
@RequestMapping("/api/cards")
public class CardController {

    private final CardService cardService;

    /**
     * Constructs a new CardController with the required CardService.
     *
     * @param cardService the card service to handle card logic
     */
    public CardController(CardService cardService) {
        this.cardService = cardService;
    }

    /**
     * Searches for cards matching the provided query string.
     * Matches against card name, description, types, or attacks.
     *
     * @param query the search search term/keyword
     * @return a ResponseEntity containing the list of matching CardTemplate objects
     */
    @GetMapping("/search")
    public ResponseEntity<List<CardTemplate>> search(@RequestParam String query) {
        List<CardTemplate> results = cardService.searchCards(query);
        return ResponseEntity.ok(results);
    }

    /**
     * Retrieves a specific card template by its unique identifier.
     *
     * @param id the unique ID of the card template to retrieve
     * @return a ResponseEntity containing the found CardTemplate, or 404 Not Found if not found
     */
    @GetMapping("/{id}")
    public ResponseEntity<CardTemplate> getById(@PathVariable String id) {
        CardTemplate card = cardService.getCardById(id);
        if (card == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(card);
    }
}
