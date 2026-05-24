import { Injectable, signal, computed } from '@angular/core';
import { Client, IMessage } from '@stomp/stompjs';

export interface AttackDto {
  name: string;
  cost: Array<{ type: string; amount: number }>;
  baseDamage: number;
  text: string;
  effectStrategyId: string;
}

export interface CardInstanceDto {
  instanceId: string;
  cardId: string;
  name: string;
  supertype: string;
  subtypes: string[];
  hp: number;
  remainingHp: number;
  damageCounters: number;
  attachedEnergies: CardInstanceDto[];
  attachedTool?: CardInstanceDto;
  activeEffects: string[];
  evolvedFrom?: CardInstanceDto;
  imageUrl: string;
  attacks?: AttackDto[];
}

export interface PlayerSnapshot {
  playerId: string;
  username: string;
  hand: CardInstanceDto[];
  activePokemon?: CardInstanceDto;
  bench: CardInstanceDto[];
  deckSize: number;
  prizeCardsCount: number;
  discardPile: CardInstanceDto[];
  mulliganCount: number;
  attachedEnergyThisTurn: boolean;
  playedSupporterThisTurn: boolean;
  playedStadiumThisTurn: boolean;
  retreatedThisTurn: boolean;
  attackedThisTurn: boolean;
}

export interface OpponentSnapshot {
  playerId: string;
  username: string;
  handSize: number;
  activePokemon?: CardInstanceDto;
  bench: CardInstanceDto[];
  deckSize: number;
  prizeCardsCount: number;
  discardPile: CardInstanceDto[];
  mulliganCount: number;
}

export interface ChatMessageDto {
  gameId: string;
  sender: string;
  message: string;
  timestamp: number;
}

export interface CoinFlipResult {
  playerId: string;
  reason: string;
  isHeads: boolean;
  timestamp: number;
}

export interface GameStateSnapshot {
  gameId: string;
  status: string;
  phase: string;
  turnNumber: number;
  currentTurnOwnerId: string;
  winnerId?: string;
  activeStadium?: CardInstanceDto;
  logs: string[];
  myState: PlayerSnapshot;
  opponentState: OpponentSnapshot;
  lastCoinFlip?: CoinFlipResult | null;
}


@Injectable({
  providedIn: 'root'
})
export class WebSocketService {
  private client: Client | null = null;
  private stateSignal = signal<GameStateSnapshot | null>(null);
  private errorSignal = signal<string | null>(null);
  private connectionSignal = signal<boolean>(false);
  private chatSignal = signal<ChatMessageDto[]>([]);
  private errorTimeout: any = null;

  gameState = computed(() => this.stateSignal());
  lastError = computed(() => this.errorSignal());
  isConnected = computed(() => this.connectionSignal());
  chatMessages = computed(() => this.chatSignal());

  connect(gameId: string, playerId: string): void {
    if (this.client && this.client.active) {
      this.client.deactivate();
    }

    const loc = window.location;
    // STOMP WebSocket broker URI
    const wsProto = loc.protocol === 'https:' ? 'wss:' : 'ws:';
    const brokerUrl = `${wsProto}//${loc.host}/ws`;

    const token = localStorage.getItem('token');

    this.client = new Client({
      brokerURL: brokerUrl,
      reconnectDelay: 5000,
      heartbeatIncoming: 5000, // 5s heartbeat in
      heartbeatOutgoing: 5000, // 5s heartbeat out
      connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
      onConnect: () => {
        this.connectionSignal.set(true);
        this.errorSignal.set(null);

        // Subscribe to safe snapshots
        this.client?.subscribe(`/topic/game/${gameId}/player/${playerId}`, (msg: IMessage) => {
          try {
            const snap: GameStateSnapshot = JSON.parse(msg.body);
            this.stateSignal.set(snap);
          } catch (e) {
            console.error('Error parseando snapshot', e);
          }
        });

        // Subscribe to private movement errors
        this.client?.subscribe(`/topic/game/${gameId}/player/${playerId}/errors`, (msg: IMessage) => {
          try {
            const err = JSON.parse(msg.body);
            this.errorSignal.set(err.error || 'Movimiento inválido');
            
            if (this.errorTimeout) {
              clearTimeout(this.errorTimeout);
            }
            
            // Auto-clear error after 4 seconds
            this.errorTimeout = setTimeout(() => {
              this.errorSignal.set(null);
              this.errorTimeout = null;
            }, 4000);
          } catch (e) {
            console.error('Error parseando error', e);
          }
        });

        // Subscribe to game chat
        this.client?.subscribe(`/topic/game/${gameId}/chat`, (msg: IMessage) => {
          try {
            const chatMsg: ChatMessageDto = JSON.parse(msg.body);
            this.chatSignal.update(msgs => [...msgs, chatMsg]);
          } catch (e) {
            console.error('Error parseando chat message', e);
          }
        });

        // Load initial state via REST
        this.fetchInitialSnapshot(gameId, playerId);
      },
      onDisconnect: () => {
        this.connectionSignal.set(false);
      },
      onStompError: (frame) => {
        console.error('Broker error: ' + frame.headers['message']);
        console.error('Additional details: ' + frame.body);
      }
    });

    this.client.activate();
  }

  private async fetchInitialSnapshot(gameId: string, playerId: string) {
    try {
      const token = localStorage.getItem('token');
      const headers: HeadersInit = {};
      if (token) {
        headers['Authorization'] = `Bearer ${token}`;
      }
      const res = await fetch(`/api/games/${gameId}/snapshot/${playerId}`, { headers });
      if (res.ok) {
        const snap = await res.json();
        this.stateSignal.set(snap);
      }
    } catch (e) {
      console.error('Error cargando snapshot inicial', e);
    }
  }

  sendAction(gameId: string, actionType: string, playerId: string, cardInstanceId?: string, targetInstanceId?: string, attackName?: string): void {
    if (!this.client || !this.client.connected) {
      this.errorSignal.set('Sin conexión al servidor');
      return;
    }

    const payload = {
      actionType,
      playerId,
      cardInstanceId,
      targetInstanceId,
      attackName
    };

    this.client.publish({
      destination: `/app/game/${gameId}/action`,
      body: JSON.stringify(payload)
    });
  }

  sendChatMessage(gameId: string, sender: string, message: string): void {
    if (!this.client || !this.client.connected) {
      return;
    }
    const payload: ChatMessageDto = {
      gameId,
      sender,
      message,
      timestamp: Date.now()
    };
    this.client.publish({
      destination: `/app/game/${gameId}/chat`,
      body: JSON.stringify(payload)
    });
  }

  disconnect(): void {
    if (this.client) {
      this.client.deactivate();
      this.client = null;
    }
    this.stateSignal.set(null);
    this.chatSignal.set([]);
    this.connectionSignal.set(false);
    if (this.errorTimeout) {
      clearTimeout(this.errorTimeout);
      this.errorTimeout = null;
    }
  }
}
