import { TestBed } from '@angular/core/testing';
import { vi, describe, it, expect, beforeEach, afterEach } from 'vitest';
import { PlayComponent } from './play.component';
import { WebSocketService, GameStateSnapshot, CardInstanceDto } from '../../services/websocket.service';
import { ActivatedRoute, Router } from '@angular/router';
import { of, BehaviorSubject } from 'rxjs';
import { signal } from '@angular/core';

describe('PlayComponent', () => {
  let component: PlayComponent;
  let webSocketServiceMock: any;
  let routerMock: any;
  let queryParamsSubject: BehaviorSubject<any>;

  let mockGameState: any;
  let mockLastError: any;
  let mockChatMessages: any;

  let originalPrompt: any;
  let originalAlert: any;
  let promptMock: any;
  let alertMock: any;

  // Mock domain objects
  const mockCard: CardInstanceDto = {
    instanceId: 'card-123',
    cardId: 'pika-01',
    name: 'Pikachu',
    supertype: 'POKEMON',
    subtypes: ['Basic'],
    hp: 60,
    remainingHp: 60,
    damageCounters: 0,
    attachedEnergies: [],
    activeEffects: [],
    imageUrl: 'pika.png'
  };

  const mockEnergyCard: CardInstanceDto = {
    instanceId: 'energy-123',
    cardId: 'energy-lightning',
    name: 'Energía Rayo',
    supertype: 'ENERGY',
    subtypes: [],
    hp: 0,
    remainingHp: 0,
    damageCounters: 0,
    attachedEnergies: [],
    activeEffects: [],
    imageUrl: 'lightning.png'
  };

  const mockMegaCard: CardInstanceDto = {
    instanceId: 'mega-123',
    cardId: 'mega-charizard',
    name: 'M Charizard EX',
    supertype: 'POKEMON',
    subtypes: ['MEGA', 'Stage 1'],
    hp: 220,
    remainingHp: 220,
    damageCounters: 0,
    attachedEnergies: [],
    activeEffects: [],
    imageUrl: 'charizard.png'
  };

  const mockPotionCard: CardInstanceDto = {
    instanceId: 'potion-123',
    cardId: 'potion-item',
    name: 'Potion',
    supertype: 'TRAINER',
    subtypes: ['Item'],
    hp: 0,
    remainingHp: 0,
    damageCounters: 0,
    attachedEnergies: [],
    activeEffects: ['HEAL_30'],
    imageUrl: 'potion.png'
  };

  const mockSnapshot: GameStateSnapshot = {
    gameId: 'game-123',
    status: 'ACTIVE',
    phase: 'MAIN',
    turnNumber: 1,
    currentTurnOwnerId: 'player-p1',
    logs: ['Partida iniciada'],
    myState: {
      playerId: 'player-p1',
      username: 'TrainerRed',
      hand: [mockCard, mockEnergyCard, mockMegaCard, mockPotionCard],
      activePokemon: undefined,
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
      playerId: 'player-p2',
      username: 'TrainerBlue',
      handSize: 5,
      activePokemon: undefined,
      bench: [],
      deckSize: 45,
      prizeCardsCount: 6,
      discardPile: [],
      mulliganCount: 0
    }
  };

  beforeEach(async () => {
    // Intercept prompts and alerts to prevent blocking tests
    originalPrompt = globalThis.prompt;
    originalAlert = globalThis.alert;
    promptMock = vi.fn();
    alertMock = vi.fn();
    globalThis.prompt = promptMock;
    globalThis.alert = alertMock;

    // Reset subjects and signals
    queryParamsSubject = new BehaviorSubject<any>({ gameId: 'game-123', playerId: 'player-p1' });

    mockGameState = signal<GameStateSnapshot | null>({ ...mockSnapshot });
    mockLastError = signal<string | null>(null);
    mockChatMessages = signal<any[]>([]);

    webSocketServiceMock = {
      gameState: mockGameState,
      lastError: mockLastError,
      chatMessages: mockChatMessages,
      connect: vi.fn(),
      disconnect: vi.fn(),
      sendAction: vi.fn(),
      sendChatMessage: vi.fn()
    };

    routerMock = {
      navigate: vi.fn()
    };

    await TestBed.configureTestingModule({
      imports: [PlayComponent],
      providers: [
        { provide: WebSocketService, useValue: webSocketServiceMock },
        { provide: Router, useValue: routerMock },
        {
          provide: ActivatedRoute,
          useValue: { queryParams: queryParamsSubject.asObservable() }
        }
      ]
    }).compileComponents();

    vi.useFakeTimers();
  });

  afterEach(() => {
    globalThis.prompt = originalPrompt;
    globalThis.alert = originalAlert;
    vi.useRealTimers();
  });

  // ==========================================
  // INITIALIZATION & ROUTING TESTS
  // ==========================================

  it('should successfully instantiate the component and read params from route', () => {
    const fixture = TestBed.createComponent(PlayComponent);
    component = fixture.componentInstance;
    fixture.detectChanges(); // triggers ngOnInit

    expect(component).toBeTruthy();
    expect(component.gameId).toBe('game-123');
    expect(component.playerId).toBe('player-p1');
    expect(webSocketServiceMock.connect).toHaveBeenCalledWith('game-123', 'player-p1');
  });

  it('should redirect to dashboard if gameId or playerId query parameter is missing', () => {
    // Set query params to empty values
    queryParamsSubject.next({ gameId: '', playerId: '' });

    const fixture = TestBed.createComponent(PlayComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    expect(webSocketServiceMock.connect).not.toHaveBeenCalled();
    expect(routerMock.navigate).toHaveBeenCalledWith(['/dashboard']);
  });

  it('should disconnect the websocket connection upon component destruction', () => {
    const fixture = TestBed.createComponent(PlayComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    fixture.destroy(); // triggers ngOnDestroy

    expect(webSocketServiceMock.disconnect).toHaveBeenCalledTimes(1);
  });

  // ==========================================
  // TURN, SELECTION & MULLIGAN HAND DETECTION
  // ==========================================

  it('should correctly evaluate player active turn ownership', () => {
    const fixture = TestBed.createComponent(PlayComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    // Owner is 'player-p1', matching our playerId
    expect(component.isMyTurn()).toBe(true);

    // Change current owner in snapshot
    const opponentTurnSnap = { ...mockSnapshot, currentTurnOwnerId: 'player-p2' };
    mockGameState.set(opponentTurnSnap);
    expect(component.isMyTurn()).toBe(false);
  });

  it('should update selectedCard signal on card selection', () => {
    const fixture = TestBed.createComponent(PlayComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    expect(component.selectedCard()).toBeNull();

    component.selectCard(mockCard);
    expect(component.selectedCard()).toEqual(mockCard);
  });

  it('should identify hand with no Basic Pokemon correctly during SETUP phase', () => {
    const fixture = TestBed.createComponent(PlayComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    const setupSnap: GameStateSnapshot = {
      ...mockSnapshot,
      status: 'SETUP',
      myState: {
        ...mockSnapshot.myState,
        // Hand contains only Energy and Trainer (no Basic Pokemon)
        hand: [mockEnergyCard, mockPotionCard]
      }
    };

    mockGameState.set(setupSnap);
    expect(component.hasNoBasicsInHand()).toBe(true);

    // If game status is ACTIVE, hasNoBasicsInHand must return false
    const activeSnap = { ...setupSnap, status: 'ACTIVE' };
    mockGameState.set(activeSnap);
    expect(component.hasNoBasicsInHand()).toBe(false);

    // If hand has basic Pikachu, must return false
    const setupWithPika = {
      ...setupSnap,
      myState: {
        ...setupSnap.myState,
        hand: [mockCard, mockEnergyCard]
      }
    };
    mockGameState.set(setupWithPika);
    expect(component.hasNoBasicsInHand()).toBe(false);
  });

  // ==========================================
  // BASIC ACTION DISPATCHERS & CHAT
  // ==========================================

  it('should send declareMulligan action payload', () => {
    const fixture = TestBed.createComponent(PlayComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    component.declareMulligan();
    expect(webSocketServiceMock.sendAction).toHaveBeenCalledWith('game-123', 'DECLARE_MULLIGAN', 'player-p1');
  });

  it('should send drawMulliganCard action payload', () => {
    const fixture = TestBed.createComponent(PlayComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    component.drawMulliganCard();
    expect(webSocketServiceMock.sendAction).toHaveBeenCalledWith('game-123', 'DRAW_MULLIGAN_CARD', 'player-p1');
  });

  it('should dispatch selectActive, playPokemon, attack, and endTurn action payloads', () => {
    const fixture = TestBed.createComponent(PlayComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    component.selectedCard.set(mockCard);
    component.selectActive('card-123');
    expect(webSocketServiceMock.sendAction).toHaveBeenCalledWith('game-123', 'SELECT_ACTIVE', 'player-p1', 'card-123');
    expect(component.selectedCard()).toBeNull(); // Clears selection

    component.selectedCard.set(mockCard);
    component.playPokemon('card-123');
    expect(webSocketServiceMock.sendAction).toHaveBeenCalledWith('game-123', 'PLAY_POKEMON', 'player-p1', 'card-123');
    expect(component.selectedCard()).toBeNull(); // Clears selection

    component.attack('Thunderbolt');
    expect(webSocketServiceMock.sendAction).toHaveBeenCalledWith('game-123', 'ATTACK', 'player-p1', undefined, undefined, 'Thunderbolt');

    component.endTurn();
    expect(webSocketServiceMock.sendAction).toHaveBeenCalledWith('game-123', 'END_TURN', 'player-p1');
  });

  it('should dispatch chat message and clean textbox on sendChat if msg is valid', () => {
    const fixture = TestBed.createComponent(PlayComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    const inputMock = { value: '  ¡Buen duelo!  ', trim: () => '¡Buen duelo!' } as unknown as HTMLInputElement;

    component.sendChat(inputMock);

    expect(webSocketServiceMock.sendChatMessage).toHaveBeenCalledWith('game-123', 'TrainerRed', '¡Buen duelo!');
    expect(inputMock.value).toBe(''); // Textbox cleaned
  });

  it('should not dispatch action on sendChat if text is empty', () => {
    const fixture = TestBed.createComponent(PlayComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    const inputMock = { value: '   ', trim: () => '' } as unknown as HTMLInputElement;

    component.sendChat(inputMock);

    expect(webSocketServiceMock.sendChatMessage).not.toHaveBeenCalled();
  });

  it('should clean up the game and navigate on exitGame call', () => {
    const fixture = TestBed.createComponent(PlayComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    component.exitGame();
    expect(routerMock.navigate).toHaveBeenCalledWith(['/dashboard']);
  });

  // ==========================================
  // INTERACTIVE BROWSER PROMPTS (EDGE CASES)
  // ==========================================

  it('should trigger alert and return early on promptAttachEnergy if no Pokemon is in play', () => {
    const fixture = TestBed.createComponent(PlayComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    // Set snapshot to have activePokemon as undefined and bench empty
    mockGameState.set({
      ...mockSnapshot,
      myState: {
        ...mockSnapshot.myState,
        activePokemon: undefined,
        bench: []
      }
    });

    component.promptAttachEnergy('energy-123');

    expect(alertMock).toHaveBeenCalledWith('No tienes ningún Pokémon en juego para unir energía');
    expect(promptMock).not.toHaveBeenCalled();
    expect(webSocketServiceMock.sendAction).not.toHaveBeenCalled();
  });

  it('should dispatch ATTACH_ENERGY action if a valid target is selected', () => {
    const fixture = TestBed.createComponent(PlayComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    // Set active Pokemon in game state
    mockGameState.set({
      ...mockSnapshot,
      myState: {
        ...mockSnapshot.myState,
        activePokemon: mockCard,
        bench: []
      }
    });

    // Mock choice '1' (Active Pokemon)
    promptMock.mockReturnValueOnce('1');

    component.selectedCard.set(mockEnergyCard);
    component.promptAttachEnergy('energy-123');

    expect(promptMock).toHaveBeenCalled();
    expect(webSocketServiceMock.sendAction).toHaveBeenCalledWith('game-123', 'ATTACH_ENERGY', 'player-p1', 'energy-123', 'card-123');
    expect(component.selectedCard()).toBeNull();
  });

  it('should do nothing on promptAttachEnergy if user cancels prompt or enters invalid index', () => {
    const fixture = TestBed.createComponent(PlayComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    mockGameState.set({
      ...mockSnapshot,
      myState: {
        ...mockSnapshot.myState,
        activePokemon: mockCard,
        bench: []
      }
    });

    // Prompt canceled (returns null)
    promptMock.mockReturnValueOnce(null);
    component.promptAttachEnergy('energy-123');
    expect(webSocketServiceMock.sendAction).not.toHaveBeenCalled();

    // Prompt out of index
    promptMock.mockReturnValueOnce('9');
    component.promptAttachEnergy('energy-123');
    expect(webSocketServiceMock.sendAction).not.toHaveBeenCalled();
  });

  it('should trigger alert and return early on promptEvolve if no Pokemon is in play', () => {
    const fixture = TestBed.createComponent(PlayComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    mockGameState.set({
      ...mockSnapshot,
      myState: {
        ...mockSnapshot.myState,
        activePokemon: undefined,
        bench: []
      }
    });

    component.promptEvolve('mega-123');

    expect(alertMock).toHaveBeenCalledWith('No tienes ningún Pokémon en juego para evolucionar');
    expect(promptMock).not.toHaveBeenCalled();
  });

  it('should dispatch EVOLVE_POKEMON and trigger Mega Evolution animation overlay if applicable', () => {
    const fixture = TestBed.createComponent(PlayComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    mockGameState.set({
      ...mockSnapshot,
      myState: {
        ...mockSnapshot.myState,
        activePokemon: mockCard,
        bench: []
      }
    });

    promptMock.mockReturnValueOnce('1'); // Choose active
    component.selectedCard.set(mockMegaCard); // Selecting Mega Charizard

    component.promptEvolve('mega-123');

    expect(webSocketServiceMock.sendAction).toHaveBeenCalledWith('game-123', 'EVOLVE_POKEMON', 'player-p1', 'mega-123', 'card-123');
    expect(component.showMegaAnimation()).toBe(true);
    expect(component.megaEvolutionCardName()).toBe('M Charizard EX');

    // Advance Vitest fake timers by 3.5 seconds
    vi.advanceTimersByTime(3500);
    expect(component.showMegaAnimation()).toBe(false);
  });

  it('should dispatch PLAY_TRAINER for Potion with a selected healing target', () => {
    const fixture = TestBed.createComponent(PlayComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    mockGameState.set({
      ...mockSnapshot,
      myState: {
        ...mockSnapshot.myState,
        activePokemon: mockCard,
        bench: []
      }
    });

    promptMock.mockReturnValueOnce('1'); // Select active to heal
    component.selectedCard.set(mockPotionCard);

    component.promptPlayTrainer(mockPotionCard);

    expect(promptMock).toHaveBeenCalled();
    expect(webSocketServiceMock.sendAction).toHaveBeenCalledWith('game-123', 'PLAY_TRAINER', 'player-p1', 'potion-123', 'card-123');
    expect(component.selectedCard()).toBeNull();
  });

  it('should dispatch PLAY_TRAINER directly for generic non-potion trainer cards', () => {
    const fixture = TestBed.createComponent(PlayComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    const genericTrainer: CardInstanceDto = {
      ...mockPotionCard,
      name: 'Professor Sycamore',
      activeEffects: ['DRAW_7']
    };

    component.selectedCard.set(genericTrainer);
    component.promptPlayTrainer(genericTrainer);

    expect(promptMock).not.toHaveBeenCalled();
    expect(webSocketServiceMock.sendAction).toHaveBeenCalledWith('game-123', 'PLAY_TRAINER', 'player-p1', 'potion-123');
    expect(component.selectedCard()).toBeNull();
  });

  it('should dispatch RETREAT action when promptRetreat is triggered with valid bench target', () => {
    const fixture = TestBed.createComponent(PlayComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    const benchMockPokemon: CardInstanceDto = {
      ...mockCard,
      instanceId: 'bench-card-1',
      name: 'Froakie'
    };

    mockGameState.set({
      ...mockSnapshot,
      myState: {
        ...mockSnapshot.myState,
        activePokemon: mockCard,
        bench: [benchMockPokemon]
      }
    });

    promptMock.mockReturnValueOnce('1'); // Choose Froakie from bench list
    component.selectedCard.set(mockCard);

    component.promptRetreat();

    expect(promptMock).toHaveBeenCalled();
    expect(webSocketServiceMock.sendAction).toHaveBeenCalledWith('game-123', 'RETREAT', 'player-p1', undefined, 'bench-card-1');
    expect(component.selectedCard()).toBeNull();
  });

  // ==========================================
  // CARD CHECKS & WINNER RESOLUTIONS
  // ==========================================

  it('should evaluate if a card is in hand or bench correctly', () => {
    const fixture = TestBed.createComponent(PlayComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    mockGameState.set({
      ...mockSnapshot,
      myState: {
        ...mockSnapshot.myState,
        hand: [mockCard],
        bench: [mockEnergyCard]
      }
    });

    expect(component.isInHand('card-123')).toBe(true);
    expect(component.isInHand('energy-123')).toBe(false);

    expect(component.isOnBench('energy-123')).toBe(true);
    expect(component.isOnBench('card-123')).toBe(false);

    // If snapshot is null, evaluations should return false gracefully
    mockGameState.set(null);
    expect(component.isInHand('card-123')).toBe(false);
    expect(component.isOnBench('energy-123')).toBe(false);
  });

  it('should compute winner username accurately depending on snapshot owner', () => {
    const fixture = TestBed.createComponent(PlayComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    const winnerSnap: GameStateSnapshot = {
      ...mockSnapshot,
      winnerId: 'player-p1'
    };

    // My state player matches winnerId
    mockGameState.set(winnerSnap);
    expect(component.winnerUsername()).toBe('TrainerRed');

    // Change winner to opponent ID
    const opponentWinnerSnap = { ...winnerSnap, winnerId: 'player-p2' };
    mockGameState.set(opponentWinnerSnap);
    expect(component.winnerUsername()).toBe('TrainerBlue');
  });
});
