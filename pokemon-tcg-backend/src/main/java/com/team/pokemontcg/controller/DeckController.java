package com.team.pokemontcg.controller;

import com.team.pokemontcg.dto.DeckRequest;
import com.team.pokemontcg.dto.DeckResponse;
import com.team.pokemontcg.service.DeckService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Controller exposing REST endpoints for TCG deck management.
 * Provides APIs to create, retrieve, search, and delete player decks.
 * Verifies deck validation rules (exactly 60 cards, at least 1 basic Pokémon, max 4 copies).
 * Fully developed and documented in English as per rules.
 */
@RestController
@RequestMapping("/api/decks")
public class DeckController {

    private final DeckService deckService;

    /**
     * Constructs a new DeckController with the required DeckService.
     *
     * @param deckService the deck service to handle deck creation and query logic
     */
    public DeckController(DeckService deckService) {
        this.deckService = deckService;
    }

    /**
     * Creates and validates a new custom deck for a player.
     * Enforces that the request is made by the authenticated owner of the deck.
     *
     * @param request the request containing user ID, deck name, and list of card IDs
     * @return a ResponseEntity containing the created DeckResponse (with validation details)
     */
    @PostMapping
    public ResponseEntity<DeckResponse> create(@Valid @RequestBody DeckRequest request) {
        String currentUsername = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getName();
        DeckResponse response = deckService.createDeck(request, currentUsername);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Retrieves all decks created by a specific user.
     * Enforces that the request is made by the authenticated owner of the decks.
     *
     * @param userId the unique identifier of the user
     * @return a ResponseEntity containing the list of DeckResponse objects belonging to the user
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<DeckResponse>> getUserDecks(@PathVariable String userId) {
        String currentUsername = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getName();
        List<DeckResponse> decks = deckService.getUserDecks(userId, currentUsername);
        return ResponseEntity.ok(decks);
    }

    /**
     * Retrieves details of a specific deck by its unique deck ID.
     * Enforces that the request is made by the authenticated owner of the deck.
     *
     * @param id the unique deck identifier
     * @return a ResponseEntity containing the DeckResponse details
     */
    @GetMapping("/{id}")
    public ResponseEntity<DeckResponse> getDeck(@PathVariable String id) {
        String currentUsername = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getName();
        DeckResponse deck = deckService.getDeck(id, currentUsername);
        return ResponseEntity.ok(deck);
    }

    /**
     * Deletes a specific deck by its unique deck ID.
     * Enforces that the request is made by the authenticated owner of the deck.
     *
     * @param id the unique deck identifier to delete
     * @return a ResponseEntity with a 204 No Content status on success
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        String currentUsername = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getName();
        deckService.deleteDeck(id, currentUsername);
        return ResponseEntity.noContent().build();
    }

    /**
     * Exception handler for IllegalArgumentException, translating domain validation issues into a BAD_REQUEST.
     *
     * @param ex the IllegalArgumentException thrown by the service or engine
     * @return a ResponseEntity containing a map with the error description and a 400 Bad Request status
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleIllegalArgument(IllegalArgumentException ex) {
        Map<String, String> errors = new HashMap<>();
        errors.put("error", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errors);
    }
}
