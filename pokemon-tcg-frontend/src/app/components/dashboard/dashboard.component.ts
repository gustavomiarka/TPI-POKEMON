import { Component, inject, signal, effect, OnInit, OnDestroy, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { CardService, CardTemplate } from '../../services/card.service';
import { DeckService, DeckResponse } from '../../services/deck.service';

export interface LeaderboardPlayer {
  id: string;
  username: string;
  wins: number;
  losses: number;
}

export interface MatchHistoryEntry {
  id: number;
  gameId: string;
  player1Id: string;
  player1Username: string;
  player1DeckName: string;
  player2Id: string;
  player2Username: string;
  player2DeckName: string;
  winnerId: string;
  playedAt: string;
}

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, FormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: 'dashboard.component.html',
  styleUrls: ['dashboard.component.css']
})
export class DashboardComponent implements OnInit, OnDestroy {
  authService = inject(AuthService);
  private cardService = inject(CardService);
  private deckService = inject(DeckService);
  private router = inject(Router);

  decks = signal<DeckResponse[]>([]);
  searchResults = signal<CardTemplate[]>([]);
  isEditingDeck = signal(false);

  // New features signals
  rankingList = signal<LeaderboardPlayer[]>([]);
  matchHistory = signal<MatchHistoryEntry[]>([]);

  // Deck builder states
  editingDeckId: string | null = null;
  deckName = '';
  currentDeckCardIds: string[] = [];
  currentDeckTemplates: CardTemplate[] = [];
  currentValidationErrors = signal<string[]>([]);

  // Search state
  searchQuery = '';

  // Match setup lobby states
  player1Name = '';
  player1DeckId = '';
  player2Name = 'Rival Bob';
  player2DeckId = '';
  lobbyError = signal<string | null>(null);

  // Custom premium modal states
  dashboardAlertMessage = signal<string | null>(null);
  dashboardConfirmMessage = signal<string | null>(null);
  pendingConfirmCallback = signal<(() => void) | null>(null);

  showDashboardAlert(message: string) {
    this.dashboardAlertMessage.set(message);
  }

  closeDashboardAlert() {
    this.dashboardAlertMessage.set(null);
  }

  showDashboardConfirm(message: string, onConfirm: () => void) {
    this.dashboardConfirmMessage.set(message);
    this.pendingConfirmCallback.set(() => onConfirm);
  }

  triggerConfirm() {
    const callback = this.pendingConfirmCallback();
    if (callback) {
      callback();
    }
    this.closeDashboardConfirm();
  }

  closeDashboardConfirm() {
    this.dashboardConfirmMessage.set(null);
    this.pendingConfirmCallback.set(null);
  }

  // Lobby signals
  activeLobbyTab = signal<'multiplayer' | 'bot' | 'local'>('multiplayer');
  waitingRooms = signal<any[]>([]);
  selectedBotDifficulty = signal<'EASY' | 'MEDIUM' | 'HARD'>('MEDIUM');
  private lobbyInterval: any;

  constructor() {
    this.loadDecks();
    this.loadRanking();
    this.loadMatchHistory();

    // Auto-fill active player name from logged user
    effect(() => {
      const user = this.authService.session();
      if (user) {
        this.player1Name = user.username;
      }
    });
  }

  ngOnInit() {
    this.loadWaitingRooms();
    this.lobbyInterval = setInterval(() => {
      if (this.activeLobbyTab() === 'multiplayer' && !this.isEditingDeck()) {
        this.loadWaitingRooms();
      }
    }, 3500);
  }

  ngOnDestroy() {
    if (this.lobbyInterval) {
      clearInterval(this.lobbyInterval);
    }
  }

  async loadWaitingRooms() {
    try {
      const token = localStorage.getItem('token');
      const headers: HeadersInit = {};
      if (token) {
        headers['Authorization'] = `Bearer ${token}`;
      }
      const res = await fetch('/api/games/lobby/rooms', { headers });
      if (res.ok) {
        this.waitingRooms.set(await res.json());
      }
    } catch (e) {
      console.error('Error loading waiting rooms', e);
    }
  }

  async createWaitingRoom() {
    const user = this.authService.session();
    if (!user || !this.player1DeckId) {
      this.lobbyError.set('Debes seleccionar tu mazo primero.');
      return;
    }

    try {
      const token = localStorage.getItem('token');
      const headers: HeadersInit = {};
      if (token) {
        headers['Authorization'] = `Bearer ${token}`;
      }

      const res = await fetch(`/api/games/lobby/create?hostId=${user.id}&hostName=${user.username}&hostDeckId=${this.player1DeckId}`, {
        method: 'POST',
        headers
      });

      if (!res.ok) {
        const err = await res.json();
        throw new Error(err.error || 'Error al crear la sala');
      }

      const match = await res.json();
      this.router.navigate(['/play'], {
        queryParams: {
          gameId: match.gameId,
          playerId: user.id
        }
      });
    } catch (e) {
      this.lobbyError.set((e as Error).message);
    }
  }

  async joinWaitingRoom(gameId: string) {
    const user = this.authService.session();
    if (!user || !this.player1DeckId) {
      this.lobbyError.set('Debes seleccionar tu mazo para unirte al combate.');
      return;
    }

    try {
      const token = localStorage.getItem('token');
      const headers: HeadersInit = {};
      if (token) {
        headers['Authorization'] = `Bearer ${token}`;
      }

      const res = await fetch(`/api/games/lobby/join?gameId=${gameId}&guestId=${user.id}&guestName=${user.username}&guestDeckId=${this.player1DeckId}`, {
        method: 'POST',
        headers
      });

      if (!res.ok) {
        const err = await res.json();
        throw new Error(err.error || 'Error al unirte a la sala');
      }

      const match = await res.json();
      this.router.navigate(['/play'], {
        queryParams: {
          gameId: match.gameId,
          playerId: user.id
        }
      });
    } catch (e) {
      this.lobbyError.set((e as Error).message);
    }
  }

  async startBotGame() {
    const user = this.authService.session();
    if (!user || !this.player1DeckId) {
      this.lobbyError.set('Debes seleccionar tu mazo para enfrentar al bot.');
      return;
    }

    try {
      const token = localStorage.getItem('token');
      const headers: HeadersInit = {};
      if (token) {
        headers['Authorization'] = `Bearer ${token}`;
      }

      const difficulty = this.selectedBotDifficulty();
      const res = await fetch(`/api/games/lobby/bot?playerId=${user.id}&playerName=${user.username}&playerDeckId=${this.player1DeckId}&difficulty=${difficulty}`, {
        method: 'POST',
        headers
      });

      if (!res.ok) {
        const err = await res.json();
        throw new Error(err.error || 'Error al iniciar entrenamiento con el bot');
      }

      const match = await res.json();
      this.router.navigate(['/play'], {
        queryParams: {
          gameId: match.gameId,
          playerId: user.id
        }
      });
    } catch (e) {
      this.lobbyError.set((e as Error).message);
    }
  }

  async loadDecks() {
    const user = this.authService.session();
    if (!user) return;
    try {
      const list = await this.deckService.getUserDecks(user.id);
      this.decks.set(list);
    } catch (e) {
      console.error(e);
    }
  }

  async loadRanking() {
    try {
      const res = await fetch('/api/users/ranking');
      if (res.ok) {
        this.rankingList.set(await res.json());
      }
    } catch (e) {
      console.error('Error loading ranking', e);
    }
  }

  async loadMatchHistory() {
    const user = this.authService.session();
    if (!user) return;
    try {
      const token = localStorage.getItem('token');
      const headers: HeadersInit = {};
      if (token) {
        headers['Authorization'] = `Bearer ${token}`;
      }
      const res = await fetch(`/api/users/${user.id}/history`, { headers });
      if (res.ok) {
        this.matchHistory.set(await res.json());
      }
    } catch (e) {
      console.error('Error loading match history', e);
    }
  }

  calculateWinrate(wins: number, losses: number): number {
    const total = wins + losses;
    if (total === 0) return 0;
    return Math.round((wins / total) * 100);
  }

  async toggleTheme() {
    const t = this.authService.theme() === 'dark' ? 'light' : 'dark';
    await this.authService.updateTheme(t);
  }

  goToTutorial() {
    this.router.navigate(['/tutorial']);
  }

  onLogout() {
    this.authService.logout();
    this.router.navigate(['/login']);
  }

  // Visual Deck building actions
  startCreateDeck() {
    this.editingDeckId = null;
    this.deckName = 'Nuevo Mazo';
    this.currentDeckCardIds = [];
    this.currentDeckTemplates = [];
    this.currentValidationErrors.set([]);
    this.isEditingDeck.set(true);
    this.onSearch(); // show default cards
  }

  editDeck(deck: DeckResponse) {
    this.editingDeckId = deck.id;
    this.deckName = deck.name;
    this.currentDeckCardIds = deck.cards.map(c => c.id);
    this.currentDeckTemplates = [...deck.cards];
    this.isEditingDeck.set(true);
    this.validateCurrentDeck();
    this.onSearch();
  }

  async deleteDeck(deckId: string) {
    this.showDashboardConfirm('¿Estás seguro de que quieres eliminar este mazo?', async () => {
      try {
        await this.deckService.deleteDeck(deckId);
        this.loadDecks();
      } catch (e) {
        console.error(e);
      }
    });
  }

  async onSearch() {
    try {
      const list = await this.cardService.searchCards(this.searchQuery);
      this.searchResults.set(list);
    } catch (e) {
      console.error(e);
    }
  }

  addCardToDeck(card: CardTemplate) {
    this.currentDeckCardIds.push(card.id);
    this.currentDeckTemplates.push(card);
    this.validateCurrentDeck();
  }

  removeCardFromDeck(cardId: string) {
    const idx = this.currentDeckCardIds.indexOf(cardId);
    if (idx !== -1) {
      this.currentDeckCardIds.splice(idx, 1);
      const tIdx = this.currentDeckTemplates.findIndex(c => c.id === cardId);
      if (tIdx !== -1) {
        this.currentDeckTemplates.splice(tIdx, 1);
      }
    }
    this.validateCurrentDeck();
  }

  // Group cards for the right builder list
  getGroupedDeckCards(): Array<{ card: CardTemplate, count: number }> {
    const grouped = new Map<string, { card: CardTemplate, count: number }>();
    for (const c of this.currentDeckTemplates) {
      const val = grouped.get(c.id);
      if (val) {
        val.count++;
      } else {
        grouped.set(c.id, { card: c, count: 1 });
      }
    }
    return Array.from(grouped.values()).sort((a, b) => a.card.name.localeCompare(b.card.name));
  }

  // Client-side visual validation (replicating server rules)
  validateCurrentDeck() {
    const errors: string[] = [];

    // Exactly 60 cards
    if (this.currentDeckCardIds.length !== 60) {
      errors.push(`El mazo debe contener exactamente 60 cartas (tienes: ${this.currentDeckCardIds.length})`);
    }

    // At least 1 Basic Pokemon
    const hasBasic = this.currentDeckTemplates.some(c =>
      c.supertype === 'POKEMON' && c.subtypes.includes('Basic')
    );
    if (!hasBasic) {
      errors.push('El mazo debe contener al menos 1 Pokémon Básico');
    }

    // Max 4 copies except basic energies
    const counts = new Map<string, number>();
    for (const c of this.currentDeckTemplates) {
      if (c.supertype === 'ENERGY' && c.subtypes.includes('Basic')) {
        continue;
      }
      counts.set(c.name, (counts.get(c.name) || 0) + 1);
    }
    for (const [name, count] of counts.entries()) {
      if (count > 4) {
        errors.push(`Posees ${count} copias de "${name}" (máximo permitido: 4)`);
      }
    }

    // Removed Max 1 ACE SPEC rule (not applicable for XY1)

    this.currentValidationErrors.set(errors);
  }

  cancelDeckBuild() {
    this.isEditingDeck.set(false);
  }

  async saveDeck() {
    const user = this.authService.session();
    if (!user) return;

    try {
      await this.deckService.createOrUpdateDeck(
        this.deckName,
        user.id,
        this.currentDeckCardIds
      );
      this.isEditingDeck.set(false);
      this.loadDecks();
    } catch (e) {
      this.showDashboardAlert('Error guardando mazo: ' + (e as Error).message);
    }
  }

  // Match launching
  async launchMatch(event: Event) {
    event.preventDefault();
    this.lobbyError.set(null);

    const user = this.authService.session();
    if (!user) return;

    try {
      // Trigger match creation REST endpoint
      const p2Id = 'player-rival-id'; // standard local rival id

      const token = localStorage.getItem('token');
      const headers: HeadersInit = {};
      if (token) {
        headers['Authorization'] = `Bearer ${token}`;
      }

      const res = await fetch(`/api/games/create?p1Id=${user.id}&p1Name=${this.player1Name}&p1DeckId=${this.player1DeckId}&p2Id=${p2Id}&p2Name=${this.player2Name}&p2DeckId=${this.player2DeckId}`, {
        method: 'POST',
        headers
      });

      if (!res.ok) {
        const err = await res.json();
        throw new Error(err.error || 'Error al iniciar la partida');
      }

      const match = await res.json();
      // Redirect to the Game Board with the match details!
      this.router.navigate(['/play'], {
        queryParams: {
          gameId: match.gameId,
          playerId: user.id
        }
      });
    } catch (e) {
      this.lobbyError.set((e as Error).message);
    }
  }

  trackById(index: number, item: any): string {
    return item.id;
  }

  trackByGameId(index: number, item: any): string {
    return item.gameId;
  }

  trackByMatchId(index: number, item: any): number {
    return item.id;
  }

  trackByCardId(index: number, entry: any): string {
    return entry.card.id;
  }
}
