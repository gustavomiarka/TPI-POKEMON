import { TestBed } from '@angular/core/testing';
import { vi, describe, it, expect, beforeEach, afterEach } from 'vitest';
import { Client } from '@stomp/stompjs';

// Setup Mock Spies for Client Prototype
const mockSubscribe = vi.fn();
const mockPublish = vi.fn();
const mockActivate = vi.fn();
const mockDeactivate = vi.fn();

let lastClientInstance: Client | null = null;
const subscriptionHandlers = new Map<string, (msg: any) => void>();

// State flags for the getter spies
let isClientActive = false;
let isClientConnected = false;

// Mock the read-only getters using standard Vitest getter spying
vi.spyOn(Client.prototype, 'active', 'get').mockImplementation(() => isClientActive);
vi.spyOn(Client.prototype, 'connected', 'get').mockImplementation(() => isClientConnected);

// Dummy frame to satisfy onConnect / onDisconnect TS signatures
const dummyFrame: any = {
  command: 'CONNECTED',
  headers: {},
  body: '',
  isBinaryBody: false,
  binaryBody: new Uint8Array()
};

// Spy directly on Client prototype methods
vi.spyOn(Client.prototype, 'activate').mockImplementation(function(this: Client) {
  lastClientInstance = this;
  isClientActive = true;
  mockActivate();
});

vi.spyOn(Client.prototype, 'deactivate').mockImplementation(function(this: Client) {
  isClientActive = false;
  isClientConnected = false;
  mockDeactivate();
  return Promise.resolve();
});

vi.spyOn(Client.prototype, 'subscribe').mockImplementation(function(this: Client, destination: string, handler: (msg: any) => void) {
  subscriptionHandlers.set(destination, handler);
  mockSubscribe(destination, handler);
  return { unsubscribe: vi.fn() } as any;
});

vi.spyOn(Client.prototype, 'publish').mockImplementation(function(this: Client, params: any) {
  mockPublish(params);
});

// Import the service normally
import { WebSocketService, GameStateSnapshot } from './websocket.service';

describe('WebSocketService', () => {
  let service: WebSocketService;
  let originalFetch: any;
  let fetchMock: any;

  const mockSnapshot: GameStateSnapshot = {
    gameId: 'game-1',
    status: 'ACTIVE',
    phase: 'MAIN',
    turnNumber: 2,
    currentTurnOwnerId: 'player-1',
    logs: ['Turn started'],
    myState: {
      playerId: 'player-1',
      username: 'TrainerRed',
      hand: [],
      bench: [],
      deckSize: 45,
      prizeCardsCount: 6,
      discardPile: [],
      mulliganCount: 0,
      attachedEnergyThisTurn: false,
      playedSupporterThisTurn: false,
      playedStadiumThisTurn: false,
      retreatedThisTurn: false,
      attackedThisTurn: false
    },
    opponentState: {
      playerId: 'player-2',
      username: 'TrainerBlue',
      handSize: 5,
      bench: [],
      deckSize: 45,
      prizeCardsCount: 6,
      discardPile: [],
      mulliganCount: 0
    }
  };

  beforeEach(() => {
    // Mock the global fetch
    originalFetch = globalThis.fetch;
    fetchMock = vi.fn().mockImplementation(() =>
      Promise.resolve({
        ok: true,
        json: () => Promise.resolve(mockSnapshot)
      })
    );
    globalThis.fetch = fetchMock;

    // Reset tracking state and flags
    lastClientInstance = null;
    isClientActive = false;
    isClientConnected = false;
    subscriptionHandlers.clear();
    mockSubscribe.mockClear();
    mockPublish.mockClear();
    mockActivate.mockClear();
    mockDeactivate.mockClear();

    vi.useFakeTimers();

    TestBed.configureTestingModule({
      providers: [WebSocketService]
    });
    service = TestBed.inject(WebSocketService);
  });

  afterEach(() => {
    globalThis.fetch = originalFetch;
    vi.useRealTimers();
  });

  // ==========================================
  // AVERAGE CASES
  // ==========================================

  it('should successfully instantiate the service and expose reactive signals', () => {
    expect(service).toBeTruthy();
    expect(service.isConnected()).toBe(false);
    expect(service.gameState()).toBeNull();
    expect(service.lastError()).toBeNull();
  });

  it('should create and activate STOMP client on connect, and fetch the initial REST state', async () => {
    service.connect('game-1', 'player-1');

    expect(mockActivate).toHaveBeenCalledTimes(1);
    expect(lastClientInstance).toBeTruthy();

    // Trigger STOMP connection
    isClientConnected = true;
    lastClientInstance!.onConnect?.(dummyFrame);

    // Verify connection status updates
    expect(service.isConnected()).toBe(true);
    expect(service.lastError()).toBeNull();

    // Verify REST initial state load
    expect(fetchMock).toHaveBeenCalledWith('/api/games/game-1/snapshot/player-1', { headers: {} });

    // Wait for the async REST call resolving signals
    await vi.waitFor(() => {
      expect(service.gameState()).toEqual(mockSnapshot);
    });
  });

  it('should update gameState when receiving safe snapshots from STOMP subscriptions', () => {
    service.connect('game-1', 'player-1');
    lastClientInstance!.onConnect?.(dummyFrame);

    const snapshotHandler = subscriptionHandlers.get('/topic/game/game-1/player/player-1');
    expect(snapshotHandler).toBeTruthy();

    // Trigger incoming message
    const incomingSnapshot = { ...mockSnapshot, turnNumber: 3 };
    snapshotHandler!({ body: JSON.stringify(incomingSnapshot) } as any);

    expect(service.gameState()).toEqual(incomingSnapshot);
  });

  it('should publish action payload to websocket broker when client is online', () => {
    service.connect('game-1', 'player-1');
    isClientConnected = true;

    service.sendAction('game-1', 'PLAY_CARD', 'player-1', 'card-pika', 'target-bench', 'Thunderbolt');

    expect(mockPublish).toHaveBeenCalledWith({
      destination: '/app/game/game-1/action',
      body: JSON.stringify({
        actionType: 'PLAY_CARD',
        playerId: 'player-1',
        cardInstanceId: 'card-pika',
        targetInstanceId: 'target-bench',
        attackName: 'Thunderbolt'
      })
    });
  });

  it('should cleans up state, signals and deactivates client on disconnect', () => {
    service.connect('game-1', 'player-1');
    isClientConnected = true;
    lastClientInstance!.onConnect?.(dummyFrame);

    service.disconnect();

    expect(mockDeactivate).toHaveBeenCalledTimes(1);
    expect(service.isConnected()).toBe(false);
    expect(service.gameState()).toBeNull();
  });

  // ==========================================
  // EDGE CASES
  // ==========================================

  it('should deactivate existing client if connect is called multiple times', () => {
    service.connect('game-1', 'player-1');
    isClientActive = true;

    service.connect('game-1', 'player-1');

    // Deactivates first client before activating the second
    expect(mockDeactivate).toHaveBeenCalledTimes(1);
    expect(mockActivate).toHaveBeenCalledTimes(2);
  });

  it('should not crash if safe snapshot STOMP message contains corrupted JSON', () => {
    service.connect('game-1', 'player-1');
    lastClientInstance!.onConnect?.(dummyFrame);

    const snapshotHandler = subscriptionHandlers.get('/topic/game/game-1/player/player-1');
    
    // Should catch the parse exception silently
    expect(() => {
      snapshotHandler!({ body: '{invalid-json' } as any);
    }).not.toThrow();

    // State remains null
    expect(service.gameState()).toBeNull();
  });

  it('should handle private movement errors, set lastError signal, and clear it after 4 seconds', () => {
    service.connect('game-1', 'player-1');
    lastClientInstance!.onConnect?.(dummyFrame);

    const errorHandler = subscriptionHandlers.get('/topic/game/game-1/player/player-1/errors');
    expect(errorHandler).toBeTruthy();

    errorHandler!({ body: JSON.stringify({ error: 'La Banca está llena (máximo 5 Pokémon)' }) } as any);

    expect(service.lastError()).toBe('La Banca está llena (máximo 5 Pokémon)');

    // Advance fake timers by 3.99 seconds (error still present)
    vi.advanceTimersByTime(3999);
    expect(service.lastError()).toBe('La Banca está llena (máximo 5 Pokémon)');

    // Advance by the last millisecond (cleared!)
    vi.advanceTimersByTime(1);
    expect(service.lastError()).toBeNull();
  });

  it('should fallback to default error message if private error payload has no error key', () => {
    service.connect('game-1', 'player-1');
    lastClientInstance!.onConnect?.(dummyFrame);

    const errorHandler = subscriptionHandlers.get('/topic/game/game-1/player/player-1/errors');
    errorHandler!({ body: JSON.stringify({ randomKey: 'no error msg here' }) } as any);

    expect(service.lastError()).toBe('Movimiento inválido');
  });

  it('should handle exceptions gracefully if error STOMP message is corrupted JSON', () => {
    service.connect('game-1', 'player-1');
    lastClientInstance!.onConnect?.(dummyFrame);

    const errorHandler = subscriptionHandlers.get('/topic/game/game-1/player/player-1/errors');
    expect(() => {
      errorHandler!({ body: '{corrupt' } as any);
    }).not.toThrow();
  });

  it('should handle REST initial snapshot fetch throwing an exception smoothly', async () => {
    // Mock fetch to reject
    fetchMock.mockImplementationOnce(() => Promise.reject('Network timeout'));

    service.connect('game-1', 'player-1');
    
    // Connects successfully, trigger fetch call
    expect(() => {
      lastClientInstance!.onConnect?.(dummyFrame);
    }).not.toThrow();

    // Verify it fails silently and logs the error, gameState remains null
    await vi.waitFor(() => {
      expect(service.gameState()).toBeNull();
    });
  });

  it('should set lastError if trying to send an action when offline', () => {
    service.sendAction('game-1', 'DRAW', 'player-1');
    expect(service.lastError()).toBe('Sin conexión al servidor');
  });

  it('should toggle isConnected to false when disconnect event is triggered by broker', () => {
    service.connect('game-1', 'player-1');
    isClientConnected = true;
    lastClientInstance!.onConnect?.(dummyFrame);

    expect(service.isConnected()).toBe(true);

    lastClientInstance!.onDisconnect?.(dummyFrame);
    expect(service.isConnected()).toBe(false);
  });

  it('should execute onStompError without throwing exceptions', () => {
    service.connect('game-1', 'player-1');
    
    expect(() => {
      lastClientInstance!.onStompError?.({
        headers: { message: 'Failed authentication' },
        body: 'User could not be validated'
      } as any);
    }).not.toThrow();
  });
});
