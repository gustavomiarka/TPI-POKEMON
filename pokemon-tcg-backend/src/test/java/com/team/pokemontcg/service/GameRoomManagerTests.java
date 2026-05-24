package com.team.pokemontcg.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.team.pokemontcg.dto.GameActionRequest;

import com.team.pokemontcg.engine.model.*;
import com.team.pokemontcg.entity.Deck;
import com.team.pokemontcg.entity.MatchHistory;
import com.team.pokemontcg.entity.User;
import com.team.pokemontcg.repository.DeckRepository;
import com.team.pokemontcg.repository.MatchHistoryRepository;
import com.team.pokemontcg.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class GameRoomManagerTests {

    private DeckRepository deckRepository;
    private CardService cardService;
    private SimpMessagingTemplate messagingTemplate;
    private UserRepository userRepository;
    private MatchHistoryRepository matchHistoryRepository;
    private BotService botService;

    private GameRoomManager gameRoomManager;

    private CardTemplate pikachuTemplate;
    private CardTemplate energyTemplate;
    private CardTemplate potionTemplate;
    private Deck mockDeck;
    private User testUser1;
    private User testUser2;

    @BeforeEach
    void setUp() throws Exception {
        deckRepository = mock(DeckRepository.class);
        cardService = mock(CardService.class);
        messagingTemplate = mock(SimpMessagingTemplate.class);
        userRepository = mock(UserRepository.class);
        matchHistoryRepository = mock(MatchHistoryRepository.class);
        botService = mock(BotService.class);

        var potionHandler = new com.team.pokemontcg.engine.trainer.PotionEffectHandler();
        var trainerEffectRegistry = new com.team.pokemontcg.engine.trainer.TrainerEffectRegistry(java.util.List.of(potionHandler));
        trainerEffectRegistry.init();

        gameRoomManager = new GameRoomManager(
                deckRepository, cardService, messagingTemplate,
                userRepository, matchHistoryRepository, botService,
                trainerEffectRegistry
        );

        // Pikachu
        pikachuTemplate = new CardTemplate(
                "xy1-42", "Pikachu", CardType.POKEMON, List.of("Basic"),
                60, List.of(EnergyType.LIGHTNING), EnergyType.FIGHTING, 2,
                EnergyType.METAL, -20, List.of(new EnergyCost(EnergyType.COLORLESS, 1)),
                List.of(Attack.of("Thunderbolt", List.of(new EnergyCost(EnergyType.LIGHTNING, 1)), 30, "Zap", "")),
                null, "image.png"
        );

        // Lightning Energy
        energyTemplate = new CardTemplate(
                "xy1-energy-lightning", "Lightning Energy", CardType.ENERGY, List.of("Basic"),
                0, List.of(EnergyType.LIGHTNING), null, 0, null, 0, null, null, null, "lightning.png"
        );

        // Potion
        potionTemplate = new CardTemplate(
                "xy1-trainer-potion", "Potion", CardType.TRAINER, List.of("Item"),
                0, null, null, 0, null, 0, null, null, "POTION", "potion.png"
        );

        when(cardService.getCardById("xy1-42")).thenReturn(pikachuTemplate);
        when(cardService.getCardById("xy1-energy-lightning")).thenReturn(energyTemplate);
        when(cardService.getCardById("xy1-trainer-potion")).thenReturn(potionTemplate);

        ObjectMapper mapper = new ObjectMapper();
        List<String> cardIds = new ArrayList<>();
        // Make a 60-card mock deck
        for (int i = 0; i < 4; i++) cardIds.add("xy1-42");
        for (int i = 0; i < 56; i++) cardIds.add("xy1-energy-lightning");

        mockDeck = new Deck("deck-123", "user-1", "My Deck", mapper.writeValueAsString(cardIds));
        when(deckRepository.findById("deck-123")).thenReturn(Optional.of(mockDeck));

        testUser1 = new User("user-1", "Alice", "hash", "dark");
        testUser2 = new User("user-2", "Bob", "hash", "light");
        when(userRepository.findById("user-1")).thenReturn(Optional.of(testUser1));
        when(userRepository.findById("user-2")).thenReturn(Optional.of(testUser2));
    }

    @Test
    void testCreateMatch_Success() {
        BoardState board = gameRoomManager.createMatch(
                "user-1", "Alice", "deck-123",
                "user-2", "Bob", "deck-123"
        );

        assertNotNull(board);
        assertEquals("user-1", board.getPlayer1().getPlayerId());
        assertEquals("user-2", board.getPlayer2().getPlayerId());
        assertEquals(GameStatus.SETUP, board.getStatus());
        assertNotNull(board.getGameId());
    }

    @Test
    void testCreateBotGame_Success() {
        BoardState board = gameRoomManager.createBotGame(
                "user-1", "Alice", "deck-123", "HARD"
        );

        assertNotNull(board);
        assertEquals("user-1", board.getPlayer1().getPlayerId());
        assertEquals("bot-hard", board.getPlayer2().getPlayerId());
        assertEquals("Bot (Hard)", board.getPlayer2().getUsername());
        assertEquals(GameStatus.SETUP, board.getStatus());
    }

    @Test
    void testCreateWaitingRoom_AndGetWaitingRooms() {
        BoardState board = gameRoomManager.createWaitingRoom("user-1", "Alice", "deck-123");
        assertNotNull(board);
        assertEquals(GameStatus.WAITING, board.getStatus());

        List<BoardState> waitingRooms = gameRoomManager.getWaitingRooms();
        assertEquals(1, waitingRooms.size());
        assertEquals(board.getGameId(), waitingRooms.get(0).getGameId());
    }

    @Test
    void testJoinRoom_Success() {
        BoardState waitingBoard = gameRoomManager.createWaitingRoom("user-1", "Alice", "deck-123");
        String gameId = waitingBoard.getGameId();

        BoardState activeBoard = gameRoomManager.joinRoom(gameId, "user-2", "Bob", "deck-123");
        assertNotNull(activeBoard);
        assertEquals(GameStatus.SETUP, activeBoard.getStatus());
        assertEquals("user-1", activeBoard.getPlayer1().getPlayerId());
        assertEquals("user-2", activeBoard.getPlayer2().getPlayerId());
    }

    @Test
    void testJoinRoom_RoomNotFound() {
        assertThrows(IllegalArgumentException.class, () -> 
                gameRoomManager.joinRoom("non-existent-game-id", "user-2", "Bob", "deck-123")
        );
    }

    @Test
    void testJoinRoom_NotWaiting() {
        BoardState board = gameRoomManager.createMatch(
                "user-1", "Alice", "deck-123",
                "user-2", "Bob", "deck-123"
        );
        String gameId = board.getGameId();

        assertThrows(IllegalStateException.class, () ->
                gameRoomManager.joinRoom(gameId, "user-3", "Charlie", "deck-123")
        );
    }

    @Test
    void testGetGame_SuccessAndNotFound() {
        BoardState board = gameRoomManager.createMatch(
                "user-1", "Alice", "deck-123",
                "user-2", "Bob", "deck-123"
        );
        String gameId = board.getGameId();

        BoardState retrieved = gameRoomManager.getGame(gameId);
        assertEquals(board, retrieved);

        assertThrows(IllegalArgumentException.class, () ->
                gameRoomManager.getGame("unknown-id")
        );
    }

    @Test
    void testProcessAction_InvalidAction() {
        BoardState board = gameRoomManager.createMatch(
                "user-1", "Alice", "deck-123",
                "user-2", "Bob", "deck-123"
        );
        GameActionRequest request = new GameActionRequest("INVALID_ACTION", "user-1", null, null, null);

        assertThrows(IllegalArgumentException.class, () ->
                gameRoomManager.processAction(board.getGameId(), request)
        );
    }

    @Test
    void testProcessAction_AllValidActionTypes() {
        BoardState board = gameRoomManager.createMatch(
                "user-1", "Alice", "deck-123",
                "user-2", "Bob", "deck-123"
        );
        String gameId = board.getGameId();

        // 1. SELECT_ACTIVE
        // Give cards to hand
        board.getPlayer1().getHand().add(new CardInstance("pika-1", pikachuTemplate));
        GameActionRequest selectActive = new GameActionRequest("SELECT_ACTIVE", "user-1", "pika-1", null, null);
        assertDoesNotThrow(() -> gameRoomManager.processAction(gameId, selectActive));

        // 2. DECLARE_MULLIGAN
        board.getPlayer2().getHand().clear();
        board.getPlayer2().getHand().add(new CardInstance("energy-mulligan", energyTemplate));
        GameActionRequest declareMulligan = new GameActionRequest("DECLARE_MULLIGAN", "user-2", null, null, null);
        assertDoesNotThrow(() -> gameRoomManager.processAction(gameId, declareMulligan));

        // Let's set status to ACTIVE to test combat actions
        board.setStatus(GameStatus.ACTIVE);
        board.setCurrentTurnOwnerId("user-1");
        board.setPhase(TurnPhase.MAIN);
        board.setTurnNumber(2);

        // Put active pokemon for both
        board.getPlayer1().setActivePokemon(new CardInstance("pika-1", pikachuTemplate));
        board.getPlayer2().setActivePokemon(new CardInstance("pika-2", pikachuTemplate));
        
        // Agregar pokemon a la banca de Bob (P2) para evitar que pierda si su activo es KO
        board.getPlayer2().getBench().add(new CardInstance("pika-bob-bench", pikachuTemplate));
        
        // Asegurarse de que tengan premios y mazo
        board.getPlayer1().getDeck().add(new CardInstance("e1", energyTemplate));
        board.getPlayer2().getDeck().add(new CardInstance("e2", energyTemplate));
        board.getPlayer1().getPrizeCards().add(new CardInstance("pr1", energyTemplate));
        board.getPlayer2().getPrizeCards().add(new CardInstance("pr2", energyTemplate));

        // 3. PLAY_POKEMON
        board.getPlayer1().getHand().add(new CardInstance("pika-bench", pikachuTemplate));
        GameActionRequest playPokemon = new GameActionRequest("PLAY_POKEMON", "user-1", "pika-bench", null, null);
        assertDoesNotThrow(() -> gameRoomManager.processAction(gameId, playPokemon));

        // 4. ATTACH_ENERGY
        board.getPlayer1().getHand().add(new CardInstance("energy-card", energyTemplate));
        GameActionRequest attachEnergy = new GameActionRequest("ATTACH_ENERGY", "user-1", "energy-card", "pika-1", null);
        assertDoesNotThrow(() -> gameRoomManager.processAction(gameId, attachEnergy));

        // 5. PLAY_TRAINER
        board.getPlayer1().getActivePokemon().addDamageCounters(4); // Add damage counters so Potion can be applied legally
        board.getPlayer1().getHand().add(new CardInstance("potion-card", potionTemplate));
        GameActionRequest playTrainer = new GameActionRequest("PLAY_TRAINER", "user-1", "potion-card", "pika-1", null);
        assertDoesNotThrow(() -> gameRoomManager.processAction(gameId, playTrainer));

        // 6. EVOLVE_POKEMON
        // Let's evolve pikachu on bench to Raichu
        CardInstance benchPika = new CardInstance("pika-to-evolve", pikachuTemplate);
        board.getPlayer1().getBench().add(benchPika);
        CardTemplate raichuTemplate = new CardTemplate(
                "xy1-43", "Raichu", CardType.POKEMON, List.of("Stage 1", "Evolves from Pikachu"),
                90, List.of(EnergyType.LIGHTNING), null, 0, null, 0, null,
                List.of(Attack.of("Thunderbolt", List.of(new EnergyCost(EnergyType.LIGHTNING, 1)), 30, "Zap", "")),
                null, "image.png"
        );
        CardInstance raichuCard = new CardInstance("raichu-card", raichuTemplate);
        board.getPlayer1().getHand().add(raichuCard);
        
        GameActionRequest evolve = new GameActionRequest("EVOLVE_POKEMON", "user-1", "raichu-card", "pika-to-evolve", null);
        assertDoesNotThrow(() -> gameRoomManager.processAction(gameId, evolve));

        // 7. RETREAT
        // Agregar backup pokemon a la banca ANTES del retreat para evitar KO prematuro
        CardInstance backupPika = new CardInstance("backup-pika", pikachuTemplate);
        board.getPlayer1().getBench().add(backupPika);

        CardInstance active = board.getPlayer1().getActivePokemon();
        active.attachEnergy(new CardInstance("energy-3", energyTemplate));
        active.attachEnergy(new CardInstance("energy-4", energyTemplate));

        GameActionRequest retreat = new GameActionRequest("RETREAT", "user-1", null, "backup-pika", null);
        assertDoesNotThrow(() -> gameRoomManager.processAction(gameId, retreat));

        // 8. ATTACK - Reset opponent HP to 60 (no KO)
        board.getPlayer2().getActivePokemon().setDamageCounters(0);
        board.getPlayer1().getActivePokemon().attachEnergy(new CardInstance("energy-for-raichu", energyTemplate));
        GameActionRequest attack = new GameActionRequest("ATTACK", "user-1", null, null, "Thunderbolt");
        assertDoesNotThrow(() -> gameRoomManager.processAction(gameId, attack));

        // 9. DRAW_MULLIGAN_CARD (partida aún debe estar viva)
        board.getOpponentState("user-1").incrementMulliganCount(); // Give user-1 a mulligan draw right
        GameActionRequest drawMulligan = new GameActionRequest("DRAW_MULLIGAN_CARD", "user-1", null, null, null);
        assertDoesNotThrow(() -> gameRoomManager.processAction(gameId, drawMulligan));

        // 10. END_TURN
        GameActionRequest endTurn = new GameActionRequest("END_TURN", "user-2", null, null, null);
        assertDoesNotThrow(() -> gameRoomManager.processAction(gameId, endTurn));
    }

    @Test
    void testProcessAction_MatchFinished() {
        BoardState board = gameRoomManager.createMatch(
                "user-1", "Alice", "deck-123",
                "user-2", "Bob", "deck-123"
        );
        String gameId = board.getGameId();

        board.setStatus(GameStatus.ACTIVE);
        board.setCurrentTurnOwnerId("user-1");
        board.setPhase(TurnPhase.MAIN);
        board.setTurnNumber(2);

        board.getPlayer1().setActivePokemon(new CardInstance("pika-1", pikachuTemplate));
        board.getPlayer2().setActivePokemon(new CardInstance("pika-2", pikachuTemplate));

        // Set active energy to perform attack
        board.getPlayer1().getActivePokemon().attachEnergy(new CardInstance("energy-1", energyTemplate));

        // Set opponent active HP to 10 so it gets knocked out and ends the match
        board.getPlayer2().getActivePokemon().setDamageCounters(5); // 50 damage -> 10 remaining

        // Perform attack that triggers KO and win condition
        GameActionRequest attack = new GameActionRequest("ATTACK", "user-1", null, null, "Thunderbolt");
        gameRoomManager.processAction(gameId, attack);

        // Verify the match was saved in repository and user wins updated
        verify(matchHistoryRepository, times(1)).save(any(MatchHistory.class));
        verify(userRepository, times(2)).save(any(User.class));
        assertEquals(1, testUser1.getWins());
        assertEquals(1, testUser2.getLosses());
    }

    @Test
    void testProcessAction_MatchFinished_BotMatchUpdatesLearning() {
        BoardState board = gameRoomManager.createBotGame(
                "user-1", "Alice", "deck-123", "HARD"
        );
        String gameId = board.getGameId();

        board.setStatus(GameStatus.ACTIVE);
        board.setCurrentTurnOwnerId("user-1");
        board.setPhase(TurnPhase.MAIN);
        board.setTurnNumber(2);

        board.getPlayer1().setActivePokemon(new CardInstance("pika-1", pikachuTemplate));
        board.getPlayer2().setActivePokemon(new CardInstance("pika-2", pikachuTemplate));

        // Set active energy to perform attack
        board.getPlayer1().getActivePokemon().attachEnergy(new CardInstance("energy-1", energyTemplate));
        // Set opponent active HP to 10
        board.getPlayer2().getActivePokemon().setDamageCounters(5);

        // Perform attack
        GameActionRequest attack = new GameActionRequest("ATTACK", "user-1", null, null, "Thunderbolt");
        gameRoomManager.processAction(gameId, attack);

        // Verify that bot learning was called on match finish (bot matches skip user table win/loss updates)
        verify(botService, times(1)).learnFromMatch(eq(board), eq("user-1"));
        verify(matchHistoryRepository, times(1)).save(any(MatchHistory.class));
    }
}
