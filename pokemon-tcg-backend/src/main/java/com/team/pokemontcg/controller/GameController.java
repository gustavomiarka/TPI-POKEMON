package com.team.pokemontcg.controller;

import com.team.pokemontcg.dto.GameActionRequest;
import com.team.pokemontcg.dto.GameStateSnapshot;
import com.team.pokemontcg.engine.exception.InvalidMoveException;
import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.service.GameRoomManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Controller exposing endpoints for match creation, snapshot retrieval, and the online multiplayer lobby.
 * Fully developed and documented in English as per rules.
 */
@RestController
@RequestMapping("/api/games")
public class GameController {

    private static final Logger log = LoggerFactory.getLogger(GameController.class);
    private final GameRoomManager gameRoomManager;
    private final SimpMessagingTemplate messagingTemplate;

    /**
     * Constructs a new GameController with the required GameRoomManager and SimpMessagingTemplate.
     *
     * @param gameRoomManager the room manager handling matchmaking, bot sessions, and active boards
     * @param messagingTemplate the Spring Messaging template to dispatch game states and errors to players via WebSockets
     */
    public GameController(GameRoomManager gameRoomManager, SimpMessagingTemplate messagingTemplate) {
        this.gameRoomManager = gameRoomManager;
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * POST endpoint to immediately initialize and launch a local multiplayer game room with two players.
     *
     * @param p1Id player 1 unique ID
     * @param p1Name player 1 username
     * @param p1DeckId player 1 active deck ID
     * @param p2Id player 2 unique ID
     * @param p2Name player 2 username
     * @param p2DeckId player 2 active deck ID
     * @return a ResponseEntity containing the created game ID or an error message if matchmaking initialization fails
     */
    @PostMapping("/create")
    public ResponseEntity<Map<String, String>> createMatch(
            @RequestParam String p1Id, @RequestParam String p1Name, @RequestParam String p1DeckId,
            @RequestParam String p2Id, @RequestParam String p2Name, @RequestParam String p2DeckId) {
        
        try {
            BoardState board = gameRoomManager.createMatch(p1Id, p1Name, p1DeckId, p2Id, p2Name, p2DeckId);
            Map<String, String> body = new HashMap<>();
            body.put("gameId", board.getGameId());
            return ResponseEntity.status(HttpStatus.CREATED).body(body);
        } catch (Exception e) {
            log.error("Error al crear partida", e);
            Map<String, String> body = new HashMap<>();
            body.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
        }
    }

    /**
     * POST endpoint to create a waiting multiplayer lobby room.
     *
     * @param hostId the unique user ID of the host player
     * @param hostName the username of the host player
     * @param hostDeckId the active deck ID chosen by the host player
     * @return a ResponseEntity containing the created game ID representing the lobby room
     */
    @PostMapping("/lobby/create")
    public ResponseEntity<Map<String, String>> createWaitingRoom(
            @RequestParam String hostId, @RequestParam String hostName, @RequestParam String hostDeckId) {
        try {
            BoardState board = gameRoomManager.createWaitingRoom(hostId, hostName, hostDeckId);
            Map<String, String> body = new HashMap<>();
            body.put("gameId", board.getGameId());
            return ResponseEntity.status(HttpStatus.CREATED).body(body);
        } catch (Exception e) {
            log.error("Error creating waiting room in lobby", e);
            Map<String, String> body = new HashMap<>();
            body.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
        }
    }

    /**
     * GET endpoint to list all available rooms waiting for a guest rival.
     *
     * @return a ResponseEntity containing a list of waiting lobby rooms with game ID, host ID, and host name
     */
    @GetMapping("/lobby/rooms")
    public ResponseEntity<List<Map<String, String>>> listWaitingRooms() {
        try {
            List<BoardState> rooms = gameRoomManager.getWaitingRooms();
            List<Map<String, String>> result = rooms.stream().map(board -> {
                Map<String, String> room = new HashMap<>();
                room.put("gameId", board.getGameId());
                room.put("hostId", board.getPlayer1().getPlayerId());
                room.put("hostName", board.getPlayer1().getUsername());
                return room;
            }).collect(Collectors.toList());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Error listing waiting rooms", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * POST endpoint for a player to join an existing waiting room.
     *
     * @param gameId the lobby room game identifier to join
     * @param guestId the unique user ID of the joining guest player
     * @param guestName the username of the guest player
     * @param guestDeckId the active deck ID chosen by the guest player
     * @return a ResponseEntity containing the game ID on success
     */
    @PostMapping("/lobby/join")
    public ResponseEntity<Map<String, String>> joinRoom(
            @RequestParam String gameId, @RequestParam String guestId, 
            @RequestParam String guestName, @RequestParam String guestDeckId) {
        try {
            BoardState board = gameRoomManager.joinRoom(gameId, guestId, guestName, guestDeckId);
            Map<String, String> body = new HashMap<>();
            body.put("gameId", board.getGameId());
            return ResponseEntity.ok(body);
        } catch (Exception e) {
            log.error("Error joining room in lobby", e);
            Map<String, String> body = new HashMap<>();
            body.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
        }
    }

    /**
     * POST endpoint to launch a singleplayer match against the AI Bot.
     *
     * @param playerId the human player's unique identifier
     * @param playerName the human player's username
     * @param playerDeckId the human player's chosen deck ID
     * @param difficulty the AI Bot difficulty (e.g. "easy", "normal", "hard")
     * @return a ResponseEntity containing the newly created singleplayer game room ID
     */
    @PostMapping("/lobby/bot")
    public ResponseEntity<Map<String, String>> startBotGame(
            @RequestParam String playerId, @RequestParam String playerName, 
            @RequestParam String playerDeckId, @RequestParam String difficulty) {
        try {
            BoardState board = gameRoomManager.createBotGame(playerId, playerName, playerDeckId, difficulty);
            Map<String, String> body = new HashMap<>();
            body.put("gameId", board.getGameId());
            return ResponseEntity.status(HttpStatus.CREATED).body(body);
        } catch (Exception e) {
            log.error("Error starting bot training game", e);
            Map<String, String> body = new HashMap<>();
            body.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
        }
    }

    /**
     * GET endpoint to fetch a filtered view snapshot of the match state tailored to a specific player's perspective.
     * Hides the rival's hand and unrevealed prize/deck cards to prevent cheating.
     *
     * @param gameId the unique ID of the match session
     * @param playerId the perspective player's ID requesting the snapshot
     * @return a ResponseEntity containing the game state snapshot, or 404 Not Found if match doesn't exist
     */
    @GetMapping("/{gameId}/snapshot/{playerId}")
    public ResponseEntity<GameStateSnapshot> getSnapshot(@PathVariable String gameId, @PathVariable String playerId) {
        try {
            BoardState board = gameRoomManager.getGame(gameId);
            GameStateSnapshot snapshot = GameStateSnapshot.create(board, playerId);
            return ResponseEntity.ok(snapshot);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * WebSocket STOMP message handler to dispatch player game actions.
     * Automatically captures invalid move exceptions and sends descriptive feedback back to the specific player queue.
     *
     * @param gameId the active game session ID
     * @param request the action request payload containing action type, player ID, and parameters
     */
    @MessageMapping("/game/{gameId}/action")
    public void receiveAction(@DestinationVariable String gameId, GameActionRequest request) {
        try {
            gameRoomManager.processAction(gameId, request);
        } catch (InvalidMoveException e) {
            log.warn("Movimiento inválido de WebSocket: {}", e.getMessage());
            Map<String, String> errorPayload = new HashMap<>();
            errorPayload.put("error", e.getMessage());
            messagingTemplate.convertAndSend("/topic/game/" + gameId + "/player/" + request.playerId() + "/errors", errorPayload);
        } catch (Exception e) {
            log.error("Error general procesando acción de WebSocket", e);
            Map<String, String> errorPayload = new HashMap<>();
            errorPayload.put("error", "Error inesperado del servidor: " + e.getMessage());
            messagingTemplate.convertAndSend("/topic/game/" + gameId + "/player/" + request.playerId() + "/errors", errorPayload);
        }
    }

    /**
     * WebSocket STOMP message handler to transmit multiplayer live chat messages within a game room.
     * Broadcasts the incoming ChatMessage payload to all players listening in the room.
     *
     * @param gameId the active game session ID
     * @param message the chat message payload
     */
    @MessageMapping("/game/{gameId}/chat")
    public void receiveChat(@DestinationVariable String gameId, com.team.pokemontcg.dto.ChatMessage message) {
        log.info("WebSocket chat recibido en la sala {}: [{}]: {}", gameId, message.sender(), message.message());
        messagingTemplate.convertAndSend("/topic/game/" + gameId + "/chat", message);
    }
}
