package com.team.pokemontcg.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.team.pokemontcg.config.JwtUtils;
import com.team.pokemontcg.controller.CardController;
import com.team.pokemontcg.controller.DeckController;
import com.team.pokemontcg.controller.UserController;
import com.team.pokemontcg.dto.*;
import com.team.pokemontcg.engine.model.CardTemplate;

import com.team.pokemontcg.engine.model.EnergyType;
import com.team.pokemontcg.engine.model.EnergyCost;
import com.team.pokemontcg.entity.CardCache;
import com.team.pokemontcg.entity.Deck;
import com.team.pokemontcg.entity.MatchHistory;
import com.team.pokemontcg.entity.User;
import com.team.pokemontcg.repository.CardCacheRepository;
import com.team.pokemontcg.repository.DeckRepository;
import com.team.pokemontcg.repository.MatchHistoryRepository;
import com.team.pokemontcg.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ServiceAndControllerTests {

    private UserRepository userRepository;
    private MatchHistoryRepository matchHistoryRepository;
    private PasswordEncoder passwordEncoder;
    private CardCacheRepository cardCacheRepository;
    private DeckRepository deckRepository;
    private JwtUtils jwtUtils;

    private UserService userService;
    private CardService cardService;
    private DeckService deckService;

    private UserController userController;
    private CardController cardController;
    private DeckController deckController;

    private User testUser;
    private CardCache testCardCache;
    private CardCache testEnergyCardCache;
    

    @BeforeEach
    void setUp() throws Exception {
        userRepository = mock(UserRepository.class);
        matchHistoryRepository = mock(MatchHistoryRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        cardCacheRepository = mock(CardCacheRepository.class);
        deckRepository = mock(DeckRepository.class);
        jwtUtils = mock(JwtUtils.class);

        userService = new UserService(userRepository, matchHistoryRepository, passwordEncoder);
        cardService = new CardService(cardCacheRepository);
        deckService = new DeckService(deckRepository, cardService, userRepository);

        userController = new UserController(userService, jwtUtils);
        cardController = new CardController(cardService);
        deckController = new DeckController(deckService);

        testUser = new User("user-1", "alice", "hashed_password", "dark");
        
        ObjectMapper mapper = new ObjectMapper();
        testCardCache = new CardCache(
                "xy1-42", "Pikachu", "POKEMON", "Basic", 60, "LIGHTNING",
                "FIGHTING", 2, "METAL", -20,
                mapper.writeValueAsString(List.of(new EnergyCost(EnergyType.COLORLESS, 1))),
                mapper.writeValueAsString(Collections.emptyList()),
                null, "image.png"
        );
        testEnergyCardCache = new CardCache(
                "xy1-energy-lightning", "Lightning Energy", "ENERGY", "Basic", 0, "LIGHTNING",
                null, 0, null, 0,
                "[]", "[]", null, "lightning.png"
        );
        when(cardCacheRepository.findById("xy1-energy-lightning")).thenReturn(Optional.of(testEnergyCardCache));

        // Mock SecurityContextHolder
        SecurityContext securityContext = mock(SecurityContext.class);
        Authentication authentication = mock(Authentication.class);
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getName()).thenReturn("alice");
        SecurityContextHolder.setContext(securityContext);
    }

    // =========================================================================
    // USER SERVICE TESTS
    // =========================================================================

    @Test
    void testUserService_RegisterSuccess() {
        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(passwordEncoder.encode("password")).thenReturn("hashed_password");
        when(userRepository.save(any(User.class))).thenReturn(testUser);

        RegisterRequest request = new RegisterRequest("alice", "password", "dark");
        UserResponse response = userService.register(request);

        assertNotNull(response);
        assertEquals("user-1", response.id());
        assertEquals("alice", response.username());
    }

    @Test
    void testUserService_RegisterConflict() {
        when(userRepository.existsByUsername("alice")).thenReturn(true);

        RegisterRequest request = new RegisterRequest("alice", "password", "dark");
        assertThrows(IllegalArgumentException.class, () -> userService.register(request));
    }

    @Test
    void testUserService_LoginSuccess() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("password", "hashed_password")).thenReturn(true);

        LoginRequest request = new LoginRequest("alice", "password");
        UserResponse response = userService.login(request);

        assertNotNull(response);
        assertEquals("alice", response.username());
    }

    @Test
    void testUserService_LoginUserNotFound() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.empty());

        LoginRequest request = new LoginRequest("alice", "password");
        assertThrows(IllegalArgumentException.class, () -> userService.login(request));
    }

    @Test
    void testUserService_LoginPasswordMismatch() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("wrong", "hashed_password")).thenReturn(false);

        LoginRequest request = new LoginRequest("alice", "wrong");
        assertThrows(IllegalArgumentException.class, () -> userService.login(request));
    }

    @Test
    void testUserService_UpdateThemeSuccess() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(testUser));
        when(userRepository.save(any(User.class))).thenReturn(testUser);

        UserResponse response = userService.updateTheme("user-1", "alice", "light");
        assertNotNull(response);
        assertEquals("light", testUser.getTheme());
    }

    @Test
    void testUserService_UpdateThemeUserNotFound() {
        when(userRepository.findById("user-1")).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> userService.updateTheme("user-1", "alice", "light"));
    }

    @Test
    void testUserService_UpdateThemeUnauthorized() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(testUser));
        assertThrows(IllegalArgumentException.class, () -> userService.updateTheme("user-1", "bob", "light"));
    }

    @Test
    void testUserService_GetRanking() {
        when(userRepository.findAllByOrderByWinsDesc()).thenReturn(List.of(testUser));
        List<UserResponse> ranking = userService.getRanking();
        assertEquals(1, ranking.size());
        assertEquals("alice", ranking.get(0).username());
    }

    @Test
    void testUserService_GetPlayerHistory() {
        MatchHistory match = new MatchHistory();
        match.setId("match-1");
        when(matchHistoryRepository.findByPlayerId("user-1")).thenReturn(List.of(match));

        List<MatchHistory> history = userService.getPlayerHistory("user-1");
        assertEquals(1, history.size());
        assertEquals("match-1", history.get(0).getId());
    }

    // =========================================================================
    // CARD SERVICE TESTS
    // =========================================================================

    @Test
    void testCardService_GetCardByIdCached() {
        when(cardCacheRepository.findById("xy1-42")).thenReturn(Optional.of(testCardCache));
        CardTemplate template = cardService.getCardById("xy1-42");
        assertNotNull(template);
        assertEquals("Pikachu", template.name());
    }

    @Test
    void testCardService_GetCardByIdNotCached() {
        when(cardCacheRepository.findById("xy1-42")).thenReturn(Optional.empty());
        CardTemplate template = cardService.getCardById("xy1-42");
        assertNull(template);
    }

    @Test
    void testCardService_SeedCardDatabaseAlreadySeeded() {
        when(cardCacheRepository.count()).thenReturn(10L);
        cardService.seedCardDatabase();
        verify(cardCacheRepository, never()).save(any(CardCache.class));
    }

    @Test
    void testCardService_SeedCardDatabaseTriggerSeeding() {
        when(cardCacheRepository.count()).thenReturn(0L);
        cardService.seedCardDatabase();
        verify(cardCacheRepository, atLeastOnce()).save(any(CardCache.class));
    }

    // =========================================================================
    // DECK SERVICE TESTS
    // =========================================================================

    @Test
    void testDeckService_CreateDeckUnauthorized() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(testUser));
        DeckRequest request = new DeckRequest("My Deck", "user-2", Collections.emptyList());
        assertThrows(IllegalArgumentException.class, () -> deckService.createDeck(request, "alice"));
    }

    @Test
    void testDeckService_CreateDeckSuccess() throws Exception {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(testUser));
        
        // Seed 60 cards: 4 Pikachus (Basic Pokémon) and 56 Lightning Energies (Basic Energy)
        List<String> cardIds = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            cardIds.add("xy1-42");
        }
        for (int i = 0; i < 56; i++) {
            cardIds.add("xy1-energy-lightning");
        }
        
        when(cardCacheRepository.findById("xy1-42")).thenReturn(Optional.of(testCardCache));
        
        ObjectMapper mapper = new ObjectMapper();
        Deck testDeck = new Deck("deck-1", "user-1", "My Deck", mapper.writeValueAsString(cardIds));
        when(deckRepository.save(any(Deck.class))).thenReturn(testDeck);

        DeckRequest request = new DeckRequest("My Deck", "user-1", cardIds);
        DeckResponse response = deckService.createDeck(request, "alice");

        assertNotNull(response);
        assertEquals("My Deck", response.name());
        assertTrue(response.isValid());
    }

    @Test
    void testDeckService_GetUserDecksSuccess() throws Exception {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(testUser));
        
        ObjectMapper mapper = new ObjectMapper();
        Deck testDeck = new Deck("deck-1", "user-1", "My Deck", mapper.writeValueAsString(List.of("xy1-42")));
        when(deckRepository.findByUserId("user-1")).thenReturn(List.of(testDeck));
        when(cardCacheRepository.findById("xy1-42")).thenReturn(Optional.of(testCardCache));

        List<DeckResponse> decks = deckService.getUserDecks("user-1", "alice");
        assertEquals(1, decks.size());
        assertEquals("My Deck", decks.get(0).name());
    }

    @Test
    void testDeckService_GetUserDecksUnauthorized() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(testUser));
        assertThrows(IllegalArgumentException.class, () -> deckService.getUserDecks("user-2", "alice"));
    }

    @Test
    void testDeckService_GetDeckSuccess() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        Deck testDeck = new Deck("deck-1", "user-1", "My Deck", mapper.writeValueAsString(List.of("xy1-42")));
        when(deckRepository.findById("deck-1")).thenReturn(Optional.of(testDeck));
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(testUser));
        when(cardCacheRepository.findById("xy1-42")).thenReturn(Optional.of(testCardCache));

        DeckResponse deck = deckService.getDeck("deck-1", "alice");
        assertNotNull(deck);
        assertEquals("My Deck", deck.name());
    }

    @Test
    void testDeckService_GetDeckUnauthorized() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        Deck testDeck = new Deck("deck-1", "user-2", "My Deck", mapper.writeValueAsString(List.of("xy1-42")));
        when(deckRepository.findById("deck-1")).thenReturn(Optional.of(testDeck));
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(testUser));

        assertThrows(IllegalArgumentException.class, () -> deckService.getDeck("deck-1", "alice"));
    }

    @Test
    void testDeckService_DeleteDeckSuccess() {
        Deck testDeck = new Deck("deck-1", "user-1", "My Deck", "[]");
        when(deckRepository.findById("deck-1")).thenReturn(Optional.of(testDeck));
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(testUser));

        assertDoesNotThrow(() -> deckService.deleteDeck("deck-1", "alice"));
        verify(deckRepository, times(1)).delete(testDeck);
    }

    // =========================================================================
    // CONTROLLER TESTS
    // =========================================================================

    @Test
    void testCardController() {
        when(cardCacheRepository.findById("xy1-42")).thenReturn(Optional.of(testCardCache));
        when(cardCacheRepository.searchByName("Pikachu")).thenReturn(List.of(testCardCache));

        ResponseEntity<List<CardTemplate>> searchCards = cardController.search("Pikachu");
        assertEquals(HttpStatus.OK, searchCards.getStatusCode());
        assertEquals(1, searchCards.getBody().size());

        ResponseEntity<CardTemplate> singleCard = cardController.getById("xy1-42");
        assertEquals(HttpStatus.OK, singleCard.getStatusCode());
        assertEquals("Pikachu", singleCard.getBody().name());
    }

    @Test
    void testUserController_Register() {
        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(passwordEncoder.encode("password")).thenReturn("hashed_password");
        when(userRepository.save(any(User.class))).thenReturn(testUser);
        when(jwtUtils.generateToken("alice", "user-1")).thenReturn("jwt_token");

        RegisterRequest request = new RegisterRequest("alice", "password", "dark");
        ResponseEntity<AuthResponse> response = userController.register(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("jwt_token", response.getBody().token());
        assertEquals("alice", response.getBody().user().username());
    }

    @Test
    void testUserController_Login() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("password", "hashed_password")).thenReturn(true);
        when(jwtUtils.generateToken("alice", "user-1")).thenReturn("jwt_token");

        LoginRequest request = new LoginRequest("alice", "password");
        ResponseEntity<AuthResponse> response = userController.login(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("jwt_token", response.getBody().token());
    }

    @Test
    void testUserController_UpdateTheme() {
        when(userRepository.findById("user-1")).thenReturn(Optional.of(testUser));
        when(userRepository.save(any(User.class))).thenReturn(testUser);

        ResponseEntity<UserResponse> response = userController.updateTheme("user-1", "light");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("light", response.getBody().theme());
    }

    @Test
    void testUserController_GetRankingAndHistory() {
        when(userRepository.findAllByOrderByWinsDesc()).thenReturn(List.of(testUser));
        ResponseEntity<List<UserResponse>> ranking = userController.getRanking();
        assertEquals(HttpStatus.OK, ranking.getStatusCode());

        MatchHistory match = new MatchHistory();
        when(matchHistoryRepository.findByPlayerId("user-1")).thenReturn(List.of(match));
        ResponseEntity<List<MatchHistory>> history = userController.getPlayerHistory("user-1");
        assertEquals(HttpStatus.OK, history.getStatusCode());
    }

    @Test
    void testDeckController() throws Exception {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(testUser));

        ObjectMapper mapper = new ObjectMapper();
        
        List<String> cardIds = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            cardIds.add("xy1-42");
        }
        for (int i = 0; i < 56; i++) {
            cardIds.add("xy1-energy-lightning");
        }
        
        when(cardCacheRepository.findById("xy1-42")).thenReturn(Optional.of(testCardCache));
        
        Deck testDeck = new Deck("deck-1", "user-1", "My Deck", mapper.writeValueAsString(cardIds));
        when(deckRepository.save(any(Deck.class))).thenReturn(testDeck);
        when(deckRepository.findById("deck-1")).thenReturn(Optional.of(testDeck));
        when(deckRepository.findByUserId("user-1")).thenReturn(List.of(testDeck));

        // Create deck
        DeckRequest request = new DeckRequest("My Deck", "user-1", cardIds);
        ResponseEntity<DeckResponse> createResponse = deckController.create(request);
        assertEquals(HttpStatus.CREATED, createResponse.getStatusCode());
        assertEquals("My Deck", createResponse.getBody().name());

        // Get single deck
        ResponseEntity<DeckResponse> getResponse = deckController.getDeck("deck-1");
        assertEquals(HttpStatus.OK, getResponse.getStatusCode());
        assertEquals("My Deck", getResponse.getBody().name());

        // Get user decks
        ResponseEntity<List<DeckResponse>> listResponse = deckController.getUserDecks("user-1");
        assertEquals(HttpStatus.OK, listResponse.getStatusCode());
        assertEquals(1, listResponse.getBody().size());

        // Delete deck
        ResponseEntity<Void> deleteResponse = deckController.delete("deck-1");
        assertEquals(HttpStatus.NO_CONTENT, deleteResponse.getStatusCode());
    }
}
