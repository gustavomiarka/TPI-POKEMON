package com.team.pokemontcg.controller;

import com.team.pokemontcg.dto.ChatMessage;
import com.team.pokemontcg.dto.GameActionRequest;
import com.team.pokemontcg.dto.GameStateSnapshot;
import com.team.pokemontcg.engine.exception.InvalidMoveException;
import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.PlayerState;
import com.team.pokemontcg.service.GameRoomManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;


import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class GameControllerTests {

    private GameRoomManager gameRoomManager;
    private SimpMessagingTemplate messagingTemplate;
    private GameController gameController;

    private BoardState mockBoard;

    @BeforeEach
    void setUp() {
        gameRoomManager = mock(GameRoomManager.class);
        messagingTemplate = mock(SimpMessagingTemplate.class);
        gameController = new GameController(gameRoomManager, messagingTemplate);

        PlayerState p1 = new PlayerState("user-1", "Alice");
        PlayerState p2 = new PlayerState("user-2", "Bob");
        mockBoard = new BoardState("game-123", p1, p2);
    }

    @Test
    void testCreateMatch_Success() {
        when(gameRoomManager.createMatch("user-1", "Alice", "deck-1", "user-2", "Bob", "deck-2"))
                .thenReturn(mockBoard);

        ResponseEntity<Map<String, String>> response = gameController.createMatch(
                "user-1", "Alice", "deck-1",
                "user-2", "Bob", "deck-2"
        );

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("game-123", response.getBody().get("gameId"));
    }

    @Test
    void testCreateMatch_Failure() {
        when(gameRoomManager.createMatch(any(), any(), any(), any(), any(), any()))
                .thenThrow(new IllegalArgumentException("Invalid deck size"));

        ResponseEntity<Map<String, String>> response = gameController.createMatch(
                "user-1", "Alice", "deck-1",
                "user-2", "Bob", "deck-2"
        );

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Invalid deck size", response.getBody().get("error"));
    }

    @Test
    void testCreateWaitingRoom_Success() {
        when(gameRoomManager.createWaitingRoom("user-1", "Alice", "deck-1"))
                .thenReturn(mockBoard);

        ResponseEntity<Map<String, String>> response = gameController.createWaitingRoom("user-1", "Alice", "deck-1");

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("game-123", response.getBody().get("gameId"));
    }

    @Test
    void testCreateWaitingRoom_Failure() {
        when(gameRoomManager.createWaitingRoom(any(), any(), any()))
                .thenThrow(new RuntimeException("Database error"));

        ResponseEntity<Map<String, String>> response = gameController.createWaitingRoom("user-1", "Alice", "deck-1");

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Database error", response.getBody().get("error"));
    }

    @Test
    void testListWaitingRooms_Success() {
        BoardState waitingBoard = new BoardState("waiting-1", new PlayerState("user-1", "Alice"), new PlayerState("waiting-p2-id", "Esperando Rival"));
        when(gameRoomManager.getWaitingRooms()).thenReturn(List.of(waitingBoard));

        ResponseEntity<List<Map<String, String>>> response = gameController.listWaitingRooms();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().size());
        assertEquals("waiting-1", response.getBody().get(0).get("gameId"));
        assertEquals("user-1", response.getBody().get(0).get("hostId"));
        assertEquals("Alice", response.getBody().get(0).get("hostName"));
    }

    @Test
    void testListWaitingRooms_Failure() {
        when(gameRoomManager.getWaitingRooms()).thenThrow(new RuntimeException("Critical failure"));

        ResponseEntity<List<Map<String, String>>> response = gameController.listWaitingRooms();

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNull(response.getBody());
    }

    @Test
    void testJoinRoom_Success() {
        when(gameRoomManager.joinRoom("game-123", "user-2", "Bob", "deck-2"))
                .thenReturn(mockBoard);

        ResponseEntity<Map<String, String>> response = gameController.joinRoom("game-123", "user-2", "Bob", "deck-2");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("game-123", response.getBody().get("gameId"));
    }

    @Test
    void testJoinRoom_Failure() {
        when(gameRoomManager.joinRoom(any(), any(), any(), any()))
                .thenThrow(new IllegalStateException("Room full"));

        ResponseEntity<Map<String, String>> response = gameController.joinRoom("game-123", "user-2", "Bob", "deck-2");

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Room full", response.getBody().get("error"));
    }

    @Test
    void testStartBotGame_Success() {
        when(gameRoomManager.createBotGame("user-1", "Alice", "deck-1", "HARD"))
                .thenReturn(mockBoard);

        ResponseEntity<Map<String, String>> response = gameController.startBotGame("user-1", "Alice", "deck-1", "HARD");

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("game-123", response.getBody().get("gameId"));
    }

    @Test
    void testStartBotGame_Failure() {
        when(gameRoomManager.createBotGame(any(), any(), any(), any()))
                .thenThrow(new IllegalArgumentException("Bot error"));

        ResponseEntity<Map<String, String>> response = gameController.startBotGame("user-1", "Alice", "deck-1", "HARD");

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Bot error", response.getBody().get("error"));
    }

    @Test
    void testGetSnapshot_Success() {
        when(gameRoomManager.getGame("game-123")).thenReturn(mockBoard);

        ResponseEntity<GameStateSnapshot> response = gameController.getSnapshot("game-123", "user-1");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("game-123", response.getBody().gameId());
    }

    @Test
    void testGetSnapshot_NotFound() {
        when(gameRoomManager.getGame("game-123")).thenThrow(new IllegalArgumentException("Not found"));

        ResponseEntity<GameStateSnapshot> response = gameController.getSnapshot("game-123", "user-1");

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
    }

    @Test
    void testReceiveAction_Success() {
        GameActionRequest request = new GameActionRequest("END_TURN", "user-1", null, null, null);

        assertDoesNotThrow(() -> gameController.receiveAction("game-123", request));
        verify(gameRoomManager, times(1)).processAction("game-123", request);
    }

    @Test
    void testReceiveAction_InvalidMoveException() {
        GameActionRequest request = new GameActionRequest("END_TURN", "user-1", null, null, null);
        doThrow(new InvalidMoveException("Not your turn"))
                .when(gameRoomManager).processAction("game-123", request);

        assertDoesNotThrow(() -> gameController.receiveAction("game-123", request));
        verify(messagingTemplate, times(1)).convertAndSend(
                eq("/topic/game/game-123/player/user-1/errors"),
                any(Map.class)
        );
    }

    @Test
    void testReceiveAction_GeneralException() {
        GameActionRequest request = new GameActionRequest("END_TURN", "user-1", null, null, null);
        doThrow(new RuntimeException("Crash"))
                .when(gameRoomManager).processAction("game-123", request);

        assertDoesNotThrow(() -> gameController.receiveAction("game-123", request));
        verify(messagingTemplate, times(1)).convertAndSend(
                eq("/topic/game/game-123/player/user-1/errors"),
                any(Map.class)
        );
    }

    @Test
    void testReceiveChat() {
        ChatMessage chat = new ChatMessage("game-123", "Alice", "Hello!", System.currentTimeMillis());

        assertDoesNotThrow(() -> gameController.receiveChat("game-123", chat));
        verify(messagingTemplate, times(1)).convertAndSend(
                "/topic/game/game-123/chat",
                chat
        );
    }
}
