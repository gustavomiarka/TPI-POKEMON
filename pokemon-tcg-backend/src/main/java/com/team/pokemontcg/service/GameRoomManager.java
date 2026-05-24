package com.team.pokemontcg.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.team.pokemontcg.dto.GameActionRequest;
import com.team.pokemontcg.dto.GameStateSnapshot;
import com.team.pokemontcg.engine.CoinService;
import com.team.pokemontcg.engine.GameEngineFacade;
import com.team.pokemontcg.engine.GameEngineFacadeImpl;
import com.team.pokemontcg.engine.SecureRandomCoinService;
import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.CardInstance;
import com.team.pokemontcg.engine.model.CardTemplate;
import com.team.pokemontcg.engine.model.GameStatus;
import com.team.pokemontcg.entity.Deck;
import com.team.pokemontcg.entity.MatchHistory;
import com.team.pokemontcg.repository.DeckRepository;
import com.team.pokemontcg.repository.MatchHistoryRepository;
import com.team.pokemontcg.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Service orchestrating game rooms, matchmaking lobby, and Bot execution threads.
 * Fully developed and documented in English as per academic rules.
 */
@Service
public class GameRoomManager {

    private static final Logger log = LoggerFactory.getLogger(GameRoomManager.class);
    
    private final Map<String, BoardState> activeGames = new ConcurrentHashMap<>();
    private final Map<String, String> roomDecks = new ConcurrentHashMap<>();
    private final Map<String, String> botDifficulties = new ConcurrentHashMap<>();
    private final Map<String, Long> lastActivity = new ConcurrentHashMap<>();
    
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(20);

    private final GameEngineFacade gameEngineFacade;
    private final DeckRepository deckRepository;
    private final CardService cardService;
    private final SimpMessagingTemplate messagingTemplate;
    private final UserRepository userRepository;
    private final MatchHistoryRepository matchHistoryRepository;
    private final BotService botService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public GameRoomManager(DeckRepository deckRepository, CardService cardService, 
                           SimpMessagingTemplate messagingTemplate, UserRepository userRepository, 
                           MatchHistoryRepository matchHistoryRepository, BotService botService,
                           com.team.pokemontcg.engine.trainer.TrainerEffectRegistry trainerEffectRegistry) {
        this.deckRepository = deckRepository;
        this.cardService = cardService;
        this.messagingTemplate = messagingTemplate;
        this.userRepository = userRepository;
        this.matchHistoryRepository = matchHistoryRepository;
        this.botService = botService;
        
        CoinService secureCoinService = new SecureRandomCoinService();
        this.gameEngineFacade = new GameEngineFacadeImpl(secureCoinService, trainerEffectRegistry);
    }

    public BoardState createMatch(String p1Id, String p1Name, String p1DeckId,
                                 String p2Id, String p2Name, String p2DeckId) {
        String gameId = UUID.randomUUID().toString();
        BoardState board = gameEngineFacade.createGame(gameId, p1Id, p1Name, p2Id, p2Name);

        List<CardInstance> deck1 = loadDeck(p1DeckId);
        List<CardInstance> deck2 = loadDeck(p2DeckId);

        gameEngineFacade.setupMatch(board, deck1, deck2);

        activeGames.put(gameId, board);
        lastActivity.put(gameId, System.currentTimeMillis());
        log.info("Nueva partida creada. ID: {} (P1: {}, P2: {})", gameId, p1Name, p2Name);

        return board;
    }

    /**
     * Creates a singleplayer training match against an AI Bot.
     * Uses Option A: clones the player's active deck for the bot.
     */
    public BoardState createBotGame(String p1Id, String p1Name, String p1DeckId, String difficulty) {
        String gameId = UUID.randomUUID().toString();
        String p2Id = "bot-" + difficulty.toLowerCase();
        String p2Name = "Bot (" + difficulty.substring(0, 1).toUpperCase() + difficulty.substring(1).toLowerCase() + ")";

        BoardState board = gameEngineFacade.createGame(gameId, p1Id, p1Name, p2Id, p2Name);

        List<CardInstance> deck1 = loadDeck(p1DeckId);
        List<CardInstance> deck2 = loadDeck(p1DeckId); // Option A: Mirror deck!

        gameEngineFacade.setupMatch(board, deck1, deck2);

        activeGames.put(gameId, board);
        lastActivity.put(gameId, System.currentTimeMillis());
        botDifficulties.put(gameId, difficulty.toUpperCase());

        log.info("Bot game created. ID: {}, Difficulty: {}", gameId, difficulty);

        // Auto trigger setup phase bot action
        triggerBotActionAsync(board);

        return board;
    }

    /**
     * Creates a waiting multiplayer lobby room in WAITING status.
     */
    public BoardState createWaitingRoom(String hostId, String hostName, String hostDeckId) {
        String gameId = UUID.randomUUID().toString();
        BoardState board = gameEngineFacade.createGame(gameId, hostId, hostName, "waiting-p2-id", "Esperando Rival");
        board.setStatus(GameStatus.WAITING);

        activeGames.put(gameId, board);
        lastActivity.put(gameId, System.currentTimeMillis());
        roomDecks.put(gameId, hostDeckId);

        log.info("Multiplayer lobby room created. ID: {}, Host: {}", gameId, hostName);
        return board;
    }

    /**
     * Joins an existing WAITING multiplayer room, starting the setup phase.
     */
    public BoardState joinRoom(String gameId, String guestId, String guestName, String guestDeckId) {
        BoardState board = activeGames.get(gameId);
        if (board == null) {
            throw new IllegalArgumentException("Sala de espera no encontrada");
        }
        if (board.getStatus() != GameStatus.WAITING) {
            throw new IllegalStateException("La sala ya no está disponible");
        }

        String hostId = board.getPlayer1().getPlayerId();
        String hostName = board.getPlayer1().getUsername();
        String hostDeckId = roomDecks.get(gameId);

        if (hostDeckId == null) {
            throw new IllegalStateException("Mazo del host no encontrado en caché");
        }

        // Re-create the board state with the actual guest to replace placeholder
        BoardState activeBoard = gameEngineFacade.createGame(gameId, hostId, hostName, guestId, guestName);
        activeBoard.setStatus(GameStatus.SETUP);

        List<CardInstance> hostDeck = loadDeck(hostDeckId);
        List<CardInstance> guestDeck = loadDeck(guestDeckId);

        gameEngineFacade.setupMatch(activeBoard, hostDeck, guestDeck);

        activeGames.put(gameId, activeBoard);
        lastActivity.put(gameId, System.currentTimeMillis());
        roomDecks.remove(gameId);

        log.info("Jugador {} se unió a la sala {}. Estado cambiado a SETUP.", guestName, gameId);

        // Broadcast setup transition to both players
        broadcastSnapshots(activeBoard);

        return activeBoard;
    }

    /**
     * Lists all rooms currently waiting for a guest rival.
     */
    public List<BoardState> getWaitingRooms() {
        return activeGames.values().stream()
                .filter(board -> board.getStatus() == GameStatus.WAITING)
                .collect(Collectors.toList());
    }

    public BoardState getGame(String gameId) {
        BoardState board = activeGames.get(gameId);
        if (board == null) {
            throw new IllegalArgumentException("Partida no encontrada");
        }
        return board;
    }

    public void processAction(String gameId, GameActionRequest request) {
        BoardState board = getGame(gameId);
        lastActivity.put(gameId, System.currentTimeMillis());

        log.info("Procesando acción: {} para jugador: {} en partida: {}", request.actionType(), request.playerId(), gameId);

        synchronized (board) {
            String type = request.actionType().toUpperCase();
            switch (type) {
                case "PLAY_POKEMON" -> gameEngineFacade.putPokemonOnBench(board, request.playerId(), request.cardInstanceId());
                case "ATTACH_ENERGY" -> gameEngineFacade.attachEnergy(board, request.playerId(), request.cardInstanceId(), request.targetInstanceId());
                case "EVOLVE_POKEMON" -> gameEngineFacade.evolvePokemon(board, request.playerId(), request.targetInstanceId(), request.cardInstanceId());
                case "RETREAT" -> gameEngineFacade.retreatPokemon(board, request.playerId(), request.targetInstanceId());
                case "PLAY_TRAINER" -> gameEngineFacade.playTrainerCard(board, request.playerId(), request.cardInstanceId(), request.targetInstanceId());
                case "ATTACK" -> gameEngineFacade.attack(board, request.playerId(), request.attackName());
                case "END_TURN" -> gameEngineFacade.endTurn(board, request.playerId());
                case "DECLARE_MULLIGAN" -> gameEngineFacade.declareMulligan(board, request.playerId());
                case "DRAW_MULLIGAN_CARD" -> gameEngineFacade.drawMulliganCard(board, request.playerId());
                case "SELECT_ACTIVE" -> gameEngineFacade.selectActivePokemon(board, request.playerId(), request.cardInstanceId());
                default -> throw new IllegalArgumentException("Acción inválida: " + request.actionType());
            }
        }

        broadcastSnapshots(board);

        if (board.getWinnerId() != null && activeGames.containsKey(board.getGameId())) {
            saveMatchResult(board);
            activeGames.remove(board.getGameId());
            botDifficulties.remove(board.getGameId()); // Clean up bot map
            lastActivity.remove(board.getGameId());
        } else {
            // Trigger asynchronous AI bot action if turn matches bot
            triggerBotActionAsync(board);
        }
    }

    /**
     * Schedules Bot turns asynchronously with an organic delay of 1 second.
     */
    private void triggerBotActionAsync(BoardState board) {
        String gameId = board.getGameId();
        String botDifficulty = botDifficulties.get(gameId);
        if (botDifficulty == null) {
            return; // Normal multiplayer game, skip bot check
        }

        // Identify which player is the Bot (usually player 2)
        String botPlayerId = board.getPlayer1().getPlayerId().startsWith("bot-") 
                ? board.getPlayer1().getPlayerId() 
                : (board.getPlayer2().getPlayerId().startsWith("bot-") ? board.getPlayer2().getPlayerId() : null);

        if (botPlayerId == null) {
            return;
        }

        scheduler.schedule(() -> {
            try {
                synchronized (board) {
                    // Re-validate state under synchronized lock
                    boolean isBotSetupAction = board.getStatus() == GameStatus.SETUP && 
                            (board.getPlayerState(botPlayerId).getActivePokemon() == null || 
                             board.getOpponentState(botPlayerId).getMulliganCount() > board.getPlayerState(botPlayerId).getMulliganCount());

                    boolean isBotTurn = board.getStatus() == GameStatus.ACTIVE && 
                            board.getCurrentTurnOwnerId().equals(botPlayerId);

                    if (!isBotSetupAction && !isBotTurn) {
                        return; // Action expired or player turn changed
                    }

                    GameActionRequest request = botService.computeNextAction(board, botPlayerId, botDifficulty);
                    if (request != null) {
                        log.info("Bot executing Scheduled Turn Action: {}", request.actionType());
                        processAction(gameId, request);
                    }
                }
            } catch (Exception e) {
                log.error("Exception in scheduled Bot play thread", e);
            }
        }, 1000, TimeUnit.MILLISECONDS);
    }

    public void broadcastSnapshots(BoardState board) {
        String p1Id = board.getPlayer1().getPlayerId();
        String p2Id = board.getPlayer2().getPlayerId();

        java.util.concurrent.CompletableFuture.runAsync(() -> {
            try {
                // To mitigate payload size, we trim the logs array for broadcast if it grows too large
                // while keeping the backend state intact.
                GameStateSnapshot p1Snapshot = GameStateSnapshot.create(board, p1Id);
                GameStateSnapshot p2Snapshot = GameStateSnapshot.create(board, p2Id);

                messagingTemplate.convertAndSend("/topic/game/" + board.getGameId() + "/player/" + p1Id, p1Snapshot);
                messagingTemplate.convertAndSend("/topic/game/" + board.getGameId() + "/player/" + p2Id, p2Snapshot);
            } catch (Exception e) {
                log.error("Error broadcasting snapshots asynchronously", e);
            }
        }, scheduler);
    }

    private List<CardInstance> loadDeck(String deckId) {
        Deck deck = deckRepository.findById(deckId)
                .orElseThrow(() -> new IllegalArgumentException("Mazo no encontrado: " + deckId));

        List<String> cardIds;
        try {
            cardIds = objectMapper.readValue(deck.getCardIdsJson(), new TypeReference<List<String>>() {});
        } catch (Exception e) {
            cardIds = Collections.emptyList();
        }

        List<CardInstance> cardInstances = new ArrayList<>();
        int count = 0;
        java.util.Map<String, CardTemplate> cardMap = cardService.getCardsByIds(cardIds);
        for (String id : cardIds) {
            CardTemplate template = cardMap.get(id);
            if (template != null) {
                cardInstances.add(new CardInstance("instance-" + deckId + "-" + (count++), template));
            }
        }
        return cardInstances;
    }

    private void saveMatchResult(BoardState board) {
        try {
            String gameId = board.getGameId();
            String p1Id = board.getPlayer1().getPlayerId();
            String p1Name = board.getPlayer1().getUsername();
            String p2Id = board.getPlayer2().getPlayerId();
            String p2Name = board.getPlayer2().getUsername();
            String winnerId = board.getWinnerId();
            String winnerName = null;

            if (winnerId != null) {
                if (winnerId.equals(p1Id)) {
                    winnerName = p1Name;
                } else if (winnerId.equals(p2Id)) {
                    winnerName = p2Name;
                } else if (winnerId.equals("SUDDEN_DEATH")) {
                    winnerName = "MUERTE SÚBITA";
                }
            }

            String p1DeckName = "Mazo Personalizado P1";
            String p2DeckName = "Mazo Personalizado P2";

            MatchHistory history = new MatchHistory(
                    gameId, p1Id, p1Name, p2Id, p2Name,
                    winnerId, winnerName, p1DeckName, p2DeckName, board.getTurnNumber()
            );

            matchHistoryRepository.save(history);
            log.info("Partida finalizada registrada en base de datos. Ganador: {}", winnerName);

            // Update user wins and losses (skip if SUDDEN_DEATH or special bot matches)
            boolean isBotMatch = p1Id.startsWith("bot-") || p2Id.startsWith("bot-");
            if (winnerId != null && !winnerId.equals("SUDDEN_DEATH") && !isBotMatch) {
                userRepository.findById(p1Id).ifPresent(user -> {
                    if (winnerId.equals(p1Id)) {
                        user.setWins(user.getWins() + 1);
                    } else {
                        user.setLosses(user.getLosses() + 1);
                    }
                    userRepository.save(user);
                });

                userRepository.findById(p2Id).ifPresent(user -> {
                    if (winnerId.equals(p2Id)) {
                        user.setWins(user.getWins() + 1);
                    } else {
                        user.setLosses(user.getLosses() + 1);
                    }
                    userRepository.save(user);
                });
            }

            // Trigger AI Bot persistent style learning asynchronously
            if (isBotMatch) {
                String humanId = p1Id.startsWith("bot-") ? p2Id : p1Id;
                botService.learnFromMatch(board, humanId);
            }

        } catch (Exception e) {
            log.error("Error al guardar el resultado de la partida", e);
        }
    }

    @org.springframework.scheduling.annotation.Scheduled(fixedRate = 600000)
    public void evictIdleMatches() {
        long now = System.currentTimeMillis();
        long threshold = 1800000; // 30 minutes
        for (Map.Entry<String, Long> entry : lastActivity.entrySet()) {
            if (now - entry.getValue() > threshold) {
                String gameId = entry.getKey();
                activeGames.remove(gameId);
                botDifficulties.remove(gameId);
                roomDecks.remove(gameId);
                lastActivity.remove(gameId);
                log.info("Evicted abandoned idle match to prevent memory leak: {}", gameId);
            }
        }
    }
}
