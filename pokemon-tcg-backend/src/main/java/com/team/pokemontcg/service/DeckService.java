package com.team.pokemontcg.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.team.pokemontcg.dto.DeckRequest;
import com.team.pokemontcg.dto.DeckResponse;
import com.team.pokemontcg.engine.model.CardTemplate;
import com.team.pokemontcg.entity.Deck;
import com.team.pokemontcg.entity.User;
import com.team.pokemontcg.repository.DeckRepository;
import com.team.pokemontcg.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class DeckService {

    private final DeckRepository deckRepository;
    private final CardService cardService;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public DeckService(DeckRepository deckRepository, CardService cardService, UserRepository userRepository) {
        this.deckRepository = deckRepository;
        this.cardService = cardService;
        this.userRepository = userRepository;
    }

    @Transactional
    public DeckResponse createDeck(DeckRequest request, String currentUsername) {
        User user = userRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no autenticado"));
        if (!request.userId().equals(user.getId())) {
            throw new IllegalArgumentException("Acceso no autorizado");
        }

        // Resolve card templates first
        List<CardTemplate> cards = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        java.util.Map<String, CardTemplate> cardMap = cardService.getCardsByIds(request.cardIds());
        for (String id : request.cardIds()) {
            CardTemplate template = cardMap.get(id);
            if (template != null) {
                cards.add(template);
            } else {
                errors.add("La carta con ID: " + id + " no existe");
            }
        }

        // Validate the deck
        validateDeck(cards, errors);

        String id = UUID.randomUUID().toString();
        String json;
        try {
            json = objectMapper.writeValueAsString(request.cardIds());
        } catch (Exception e) {
            throw new RuntimeException("Error guardando el mazo");
        }

        Deck deck = new Deck(id, request.userId(), request.name(), json);
        Deck saved = deckRepository.save(deck);

        return new DeckResponse(saved.getId(), saved.getUserId(), saved.getName(), cards, errors.isEmpty(), errors);
    }

    @Transactional(readOnly = true)
    public List<DeckResponse> getUserDecks(String userId, String currentUsername) {
        User user = userRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no autenticado"));
        if (!userId.equals(user.getId())) {
            throw new IllegalArgumentException("Acceso no autorizado");
        }

        List<Deck> decks = deckRepository.findByUserId(userId);
        List<DeckResponse> responses = new ArrayList<>();
        for (Deck deck : decks) {
            responses.add(mapToResponse(deck));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public DeckResponse getDeck(String deckId, String currentUsername) {
        Deck deck = deckRepository.findById(deckId)
                .orElseThrow(() -> new IllegalArgumentException("Mazo no encontrado"));
        User user = userRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no autenticado"));
        if (!deck.getUserId().equals(user.getId())) {
            throw new IllegalArgumentException("Acceso no autorizado");
        }
        return mapToResponse(deck);
    }

    @Transactional
    public void deleteDeck(String deckId, String currentUsername) {
        Deck deck = deckRepository.findById(deckId)
                .orElseThrow(() -> new IllegalArgumentException("Mazo no encontrado"));
        User user = userRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no autenticado"));
        if (!deck.getUserId().equals(user.getId())) {
            throw new IllegalArgumentException("Acceso no autorizado");
        }
        deckRepository.delete(deck);
    }

    private void validateDeck(List<CardTemplate> cards, List<String> errors) {
        // Rule 1: Exactly 60 cards
        if (cards.size() != 60) {
            errors.add("El mazo debe contener exactamente 60 cartas (tienes: " + cards.size() + ")");
        }

        // Rule 2: At least 1 Basic Pokemon
        boolean hasBasicPokemon = cards.stream()
                .anyMatch(CardTemplate::isBasicPokemon);
        if (!hasBasicPokemon) {
            errors.add("El mazo debe contener al menos 1 Pokémon Básico");
        }

        // Rule 3: Max 4 copies with the same name (except basic Energies)
        Map<String, Integer> cardNameCounts = new HashMap<>();
        for (CardTemplate card : cards) {
            // Basic energy templates are exempt from the 4-copy rule
            if (card.isEnergy() && card.isBasicEnergy()) {
                continue;
            }
            cardNameCounts.put(card.name(), cardNameCounts.getOrDefault(card.name(), 0) + 1);
        }

        for (Map.Entry<String, Integer> entry : cardNameCounts.entrySet()) {
            if (entry.getValue() > 4) {
                errors.add("Posees " + entry.getValue() + " copias de \"" + entry.getKey() + "\" (máximo permitido: 4)");
            }
        }

        // Removed Rule 4: Max 1 ACE SPEC card (not applicable for XY1)
    }

    private DeckResponse mapToResponse(Deck deck) {
        List<String> cardIds;
        try {
            cardIds = objectMapper.readValue(deck.getCardIdsJson(), new TypeReference<List<String>>() {});
        } catch (Exception e) {
            cardIds = Collections.emptyList();
        }

        List<CardTemplate> cards = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        java.util.Map<String, CardTemplate> cardMap = cardService.getCardsByIds(cardIds);
        for (String id : cardIds) {
            CardTemplate template = cardMap.get(id);
            if (template != null) {
                cards.add(template);
            } else {
                errors.add("La carta con ID: " + id + " no existe en la base de datos");
            }
        }

        validateDeck(cards, errors);

        return new DeckResponse(deck.getId(), deck.getUserId(), deck.getName(), cards, errors.isEmpty(), errors);
    }
}
