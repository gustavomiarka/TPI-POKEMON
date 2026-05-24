import { Component, inject, OnInit, OnDestroy, signal, effect, ChangeDetectionStrategy, computed, HostListener, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { WebSocketService, CardInstanceDto, GameStateSnapshot } from '../../services/websocket.service';
import { DragDropModule, CdkDragDrop } from '@angular/cdk/drag-drop';

@Component({
  selector: 'app-play',
  standalone: true,
  imports: [CommonModule, DragDropModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './play.component.html',
  styleUrl: './play.component.css'
})
export class PlayComponent implements OnInit, OnDestroy {
  webSocketService = inject(WebSocketService);
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private cdr = inject(ChangeDetectorRef);
  private querySub: import('rxjs').Subscription | undefined;

  gameState = this.webSocketService.gameState;

  isMyTurn = computed(() => {
    const snap = this.gameState();
    return snap ? snap.currentTurnOwnerId === this.playerId : false;
  });

  hasNoBasicsInHand = computed(() => {
    const snap = this.gameState();
    if (!snap || snap.status !== 'SETUP') return false;
    return !snap.myState.hand.some((c: CardInstanceDto) => c.supertype === 'POKEMON' && c.subtypes.includes('Basic'));
  });

  winnerUsername = computed(() => {
    const snap = this.gameState();
    if (!snap || !snap.winnerId) return '';
    return snap.winnerId === snap.myState.playerId ? snap.myState.username : snap.opponentState.username;
  });

  trackByLog(index: number, log: string): string {
    return index + log;
  }

  trackByMsg(index: number, msg: any): string {
    return msg.timestamp || index;
  }

  trackByInstanceId(index: number, card: CardInstanceDto): string {
    return card.instanceId;
  }

  trackByFx(index: number, fx: string): string {
    return fx;
  }

  trackByEnergy(index: number, energy: any): string {
    return energy.name + index;
  }

  trackByAttack(index: number, att: any): string {
    return att.name;
  }

  selectedCard = signal<CardInstanceDto | null>(null);
  showMegaAnimation = signal<boolean>(false);
  megaEvolutionCardName = signal<string>('');
  prizeGlowCards = signal<Set<string>>(new Set());
  private previousHandIds = new Set<string>();

  // Coin Flip State Signals
  activeCoinFlip = signal<any | null>(null);
  coinSpinState = signal<'idle' | 'spinning' | 'heads' | 'tails'>('idle');
  showCoinOverlay = signal<boolean>(false);
  private lastProcessedFlipTimestamp = 0;

  coinEffect = effect(() => {
    const snap = this.webSocketService.gameState();
    if (snap && snap.lastCoinFlip) {
      const flip = snap.lastCoinFlip;
      if (flip.timestamp > this.lastProcessedFlipTimestamp) {
        this.lastProcessedFlipTimestamp = flip.timestamp;
        this.triggerCoinFlipAnimation(flip);
      }
    }
  });

  prizeGlowEffect = effect(() => {
    const snap = this.gameState();
    if (!snap) {
      this.previousHandIds.clear();
      this.prizeGlowCards.set(new Set());
      return;
    }

    const currentHandIds = new Set(snap.myState.hand.map(c => c.instanceId));
    
    // Find newly added card IDs
    const addedIds = [...currentHandIds].filter(id => !this.previousHandIds.has(id));

    if (addedIds.length > 0 && this.previousHandIds.size > 0) {
      // Check if the logs contain a prize draw message for this player
      // We look deeper (last 8 logs) since subsequent phase transitions (e.g. turn ended, turn started) append logs after drawing prizes.
      const lastLogs = snap.logs.slice(-8);
      const username = snap.myState.username;
      const isPrizeDraw = lastLogs.some(log => 
        log.includes(username) && 
        (log.includes('tomó') || log.includes('tomar')) && 
        (log.includes('Premio') || log.includes('prize'))
      );

      console.log('[Prize Draw Glow Check] Added IDs:', addedIds, 'Is Prize Draw Log found:', isPrizeDraw, 'Recent logs:', lastLogs);

      if (isPrizeDraw) {
        // Highlight these cards
        const newGlows = new Set(addedIds);
        this.prizeGlowCards.set(newGlows);
        this.cdr.markForCheck();

        // Remove the glow after 4 seconds
        setTimeout(() => {
          this.prizeGlowCards.update(glows => {
            const copy = new Set(glows);
            addedIds.forEach(id => copy.delete(id));
            return copy;
          });
          this.cdr.markForCheck();
        }, 4000);
      }
    }

    // Update previousHandIds
    this.previousHandIds = currentHandIds;
  });

  triggerCoinFlipAnimation(flip: any) {
    this.activeCoinFlip.set(flip);
    this.showCoinOverlay.set(true);
    this.coinSpinState.set('spinning');

    // 1. Spinning for 1000ms
    setTimeout(() => {
      this.coinSpinState.set(flip.isHeads ? 'heads' : 'tails');

      // 2. Display the result for another 1500ms
      setTimeout(() => {
        // Fade out
        this.coinSpinState.set('idle');
        
        // Let the fade transition finish
        setTimeout(() => {
          this.showCoinOverlay.set(false);
          this.activeCoinFlip.set(null);
        }, 300);
      }, 1500);
    }, 1000);
  }

  getCoinReasonText(): string {
    const flip = this.activeCoinFlip();
    if (!flip) return '';
    const name = flip.playerId === this.playerId ? 'Tu Pokémon' : 'El Pokémon rival';
    switch (flip.reason) {
      case 'SLEEP_CHECK':
        return `${name} chequea si se despierta (DORMIDO)`;
      case 'BURN_CHECK':
        return `${name} chequea daño por QUEMADURA`;
      case 'CONFUSION_CHECK':
        return `${name} chequea si puede atacar (CONFUNDIDO)`;
      case 'ATTACK_EFFECT':
        return `Chequeo de efecto por ATAQUE`;
      default:
        return `Lanzamiento de Moneda`;
    }
  }

  gameId = '';
  playerId = '';

  ngOnInit(): void {
    this.querySub = this.route.queryParams.subscribe(params => {
      this.gameId = params['gameId'];
      this.playerId = params['playerId'];

      if (this.gameId && this.playerId) {
        // Initialize fake history state for popstate interception
        history.pushState(null, '', location.href);
        
        // Request Fullscreen
        try {
          if (document.documentElement.requestFullscreen) {
            document.documentElement.requestFullscreen().catch(e => console.log('Fullscreen refused', e));
          }
        } catch (e) {}

        // Connect STOMP websockets
        this.webSocketService.connect(this.gameId, this.playerId);
      } else {
        this.router.navigate(['/dashboard']);
      }
    });
  }

  ngOnDestroy(): void {
    if (this.querySub) {
      this.querySub.unsubscribe();
    }
    this.webSocketService.disconnect();
  }

  // Action dispatches
  selectCard(card: CardInstanceDto) {
    this.selectedCard.set(card);
  }

  exitGame() {
    this.router.navigate(['/dashboard']);
  }

  declareMulligan() {
    this.webSocketService.sendAction(this.gameId, 'DECLARE_MULLIGAN', this.playerId);
  }

  drawMulliganCard() {
    this.webSocketService.sendAction(this.gameId, 'DRAW_MULLIGAN_CARD', this.playerId);
  }

  selectActive(instanceId: string) {
    this.webSocketService.sendAction(this.gameId, 'SELECT_ACTIVE', this.playerId, instanceId);
    this.selectedCard.set(null);
  }

  playPokemon(instanceId: string) {
    this.webSocketService.sendAction(this.gameId, 'PLAY_POKEMON', this.playerId, instanceId);
    this.selectedCard.set(null);
  }

  // --- Modals State ---
  gameAlertMessage = signal<string | null>(null);

  showGameAlert(message: string) {
    this.gameAlertMessage.set(message);
  }

  closeGameAlert() {
    this.gameAlertMessage.set(null);
  }

  // Unified Target Selector Modal State (skill-017 / CA-RF07-02)
  showTargetModal = signal<boolean>(false);
  targetModalTitle = signal<string>('');
  targetModalDescription = signal<string>('');
  targetModalOptions = signal<Array<{ id: string, name: string }>>([]);
  private pendingTargetCallback: ((targetId: string) => void) | null = null;

  openTargetSelector(title: string, description: string, options: Array<{ id: string, name: string }>, callback: (targetId: string) => void) {
    this.targetModalTitle.set(title);
    this.targetModalDescription.set(description);
    this.targetModalOptions.set(options);
    this.pendingTargetCallback = callback;
    this.showTargetModal.set(true);
  }

  selectTargetOption(targetId: string) {
    if (this.pendingTargetCallback) {
      this.pendingTargetCallback(targetId);
    }
    this.closeTargetSelector();
  }

  closeTargetSelector() {
    this.showTargetModal.set(false);
    this.pendingTargetCallback = null;
  }

  showLeaveModal = signal<boolean>(false);

  @HostListener('window:beforeunload', ['$event'])
  unloadNotification($event: any) {
    // Standard way to prompt before reload/close
    $event.returnValue = true;
  }

  @HostListener('window:popstate', ['$event'])
  onPopState(event: any) {
    // Intercept back button
    this.showLeaveModal.set(true);
    // Push state again so we don't actually leave
    history.pushState(null, '', location.href);
  }

  confirmLeave() {
    this.webSocketService.disconnect();
    try {
      if (document.exitFullscreen) {
        document.exitFullscreen().catch(() => {});
      }
    } catch(e) {}
    this.router.navigate(['/dashboard']);
  }

  cancelLeave() {
    this.showLeaveModal.set(false);
  }

  promptAttachEnergy(energyInstanceId: string) {
    const snap = this.webSocketService.gameState();
    if (!snap) return;

    const targets: Array<{ id: string, name: string }> = [];
    if (snap.myState.activePokemon) {
      targets.push({ id: snap.myState.activePokemon.instanceId, name: `${snap.myState.activePokemon.name} (Activo)` });
    }
    snap.myState.bench.forEach(c => {
      targets.push({ id: c.instanceId, name: `${c.name} (Banca)` });
    });

    if (targets.length === 0) {
      this.showGameAlert('No tienes ningún Pokémon en juego para unir energía.');
      return;
    }

    this.openTargetSelector(
      'Unir Energía',
      'Selecciona a qué Pokémon unir la carta de Energía:',
      targets,
      (targetId) => {
        this.webSocketService.sendAction(this.gameId, 'ATTACH_ENERGY', this.playerId, energyInstanceId, targetId);
        this.selectedCard.set(null);
      }
    );
  }

  promptEvolve(evolutionInstanceId: string) {
    const snap = this.webSocketService.gameState();
    if (!snap) return;

    const targets: Array<{ id: string, name: string }> = [];
    if (snap.myState.activePokemon) {
      targets.push({ id: snap.myState.activePokemon.instanceId, name: `${snap.myState.activePokemon.name} (Activo)` });
    }
    snap.myState.bench.forEach(c => {
      targets.push({ id: c.instanceId, name: `${c.name} (Banca)` });
    });

    if (targets.length === 0) {
      this.showGameAlert('No tienes ningún Pokémon en juego para evolucionar.');
      return;
    }

    this.openTargetSelector(
      'Evolucionar Pokémon',
      'Selecciona a qué Pokémon evolucionar:',
      targets,
      (targetId) => {
        const evolutionCard = this.selectedCard();
        if (evolutionCard) {
          const isMega = evolutionCard.subtypes.includes('MEGA') ||
            evolutionCard.name.toLowerCase().includes('mega') ||
            evolutionCard.name.startsWith('M ');
          if (isMega) {
            this.megaEvolutionCardName.set(evolutionCard.name);
            this.showMegaAnimation.set(true);
            setTimeout(() => {
              this.showMegaAnimation.set(false);
            }, 3500);
          }
        }

        this.webSocketService.sendAction(this.gameId, 'EVOLVE_POKEMON', this.playerId, evolutionInstanceId, targetId);
        this.selectedCard.set(null);
      }
    );
  }

  sendChat(input: HTMLInputElement): void {
    const msg = input.value.trim();
    if (!msg) return;
    const snap = this.webSocketService.gameState();
    if (!snap) return;

    this.webSocketService.sendChatMessage(this.gameId, snap.myState.username, msg);
    input.value = '';
  }

  promptPlayTrainer(card: CardInstanceDto) {
    const snap = this.webSocketService.gameState();
    if (!snap) return;

    const nameLower = card.name.toLowerCase();

    if (
      nameLower === 'potion' || 
      nameLower === 'hard charm' || 
      nameLower === 'muscle band' || 
      nameLower === 'evosoda' || 
      nameLower === 'super potion' || 
      nameLower === 'cassius'
    ) {
      const targets: Array<{ id: string, name: string }> = [];
      if (snap.myState.activePokemon) {
        targets.push({ id: snap.myState.activePokemon.instanceId, name: `${snap.myState.activePokemon.name} (Activo)` });
      }
      snap.myState.bench.forEach(c => {
        targets.push({ id: c.instanceId, name: `${c.name} (Banca)` });
      });

      if (targets.length === 0) {
        this.showGameAlert('No tienes ningún Pokémon en juego para aplicar el efecto de esta carta.');
        return;
      }

      let title = 'Seleccionar Objetivo';
      let desc = 'Selecciona a qué Pokémon aplicar el efecto:';

      if (nameLower === 'potion') {
        title = 'Curar Pokémon (30 HP)';
        desc = 'Selecciona el Pokémon a curar (30 HP):';
      } else if (nameLower === 'super potion') {
        title = 'Super Poción';
        desc = 'Selecciona el Pokémon a curar (60 HP y descartar energía):';
      } else if (nameLower === 'evosoda') {
        title = 'Evolucionar con Evosoda';
        desc = 'Selecciona a qué Pokémon evolucionar desde el mazo:';
      } else if (nameLower === 'cassius') {
        title = 'Efecto Cassius';
        desc = 'Selecciona qué Pokémon barajar en tu mazo junto a sus cartas unidas:';
      } else {
        title = 'Equipar Herramienta';
        desc = 'Selecciona a qué Pokémon unir la Herramienta:';
      }

      this.openTargetSelector(
        title,
        desc,
        targets,
        (targetId) => {
          this.webSocketService.sendAction(this.gameId, 'PLAY_TRAINER', this.playerId, card.instanceId, targetId);
          this.selectedCard.set(null);
        }
      );
    } else if (nameLower === 'switch') {
      const targets: Array<{ id: string, name: string }> = [];
      snap.myState.bench.forEach(c => {
        targets.push({ id: c.instanceId, name: `${c.name} (Banca)` });
      });

      if (targets.length === 0) {
        this.showGameAlert('No tienes Pokémon en la Banca para realizar el intercambio con el Activo.');
        return;
      }

      this.openTargetSelector(
        'Intercambiar Pokémon (Switch)',
        'Selecciona el Pokémon de la banca para cambiarlo por el Pokémon Activo:',
        targets,
        (targetId) => {
          this.webSocketService.sendAction(this.gameId, 'PLAY_TRAINER', this.playerId, card.instanceId, targetId);
          this.selectedCard.set(null);
        }
      );
    } else if (nameLower === 'team flare grunt') {
      const targets: Array<{ id: string, name: string }> = [];
      if (snap.opponentState.activePokemon) {
        targets.push({ id: snap.opponentState.activePokemon.instanceId, name: `${snap.opponentState.activePokemon.name} (Activo del Rival)` });
      }
      snap.opponentState.bench.forEach(c => {
        targets.push({ id: c.instanceId, name: `${c.name} (Banca del Rival)` });
      });

      this.openTargetSelector(
        'Team Flare Grunt',
        'Selecciona a qué Pokémon del Rival quitarle una Energía:',
        targets,
        (targetId) => {
          this.webSocketService.sendAction(this.gameId, 'PLAY_TRAINER', this.playerId, card.instanceId, targetId);
          this.selectedCard.set(null);
        }
      );
    } else {
      // Just play basic item
      this.webSocketService.sendAction(this.gameId, 'PLAY_TRAINER', this.playerId, card.instanceId);
      this.selectedCard.set(null);
    }
  }

  promptRetreat() {
    const snap = this.webSocketService.gameState();
    if (!snap) return;

    const targets: Array<{ id: string, name: string }> = [];
    snap.myState.bench.forEach(c => {
      targets.push({ id: c.instanceId, name: c.name });
    });

    this.openTargetSelector(
      'Retirar Pokémon',
      'Selecciona el Pokémon de la Banca para colocarlo Activo:',
      targets,
      (targetId) => {
        this.webSocketService.sendAction(this.gameId, 'RETREAT', this.playerId, undefined, targetId);
        this.selectedCard.set(null);
      }
    );
  }

  attack(attackName: string) {
    this.webSocketService.sendAction(this.gameId, 'ATTACK', this.playerId, undefined, undefined, attackName);
  }

  endTurn() {
    this.webSocketService.sendAction(this.gameId, 'END_TURN', this.playerId);
  }

  isInHand(instanceId: string): boolean {
    const snap = this.webSocketService.gameState();
    return snap ? snap.myState.hand.some(c => c.instanceId === instanceId) : false;
  }

  isOnBench(instanceId: string): boolean {
    const snap = this.webSocketService.gameState();
    return snap ? snap.myState.bench.some(c => c.instanceId === instanceId) : false;
  }

  // --- Drag and Drop (skill-017) ---
  draggedCard = signal<CardInstanceDto | null>(null);

  onDragStart(card: CardInstanceDto) {
    this.draggedCard.set(card);
  }

  onDragEnd() {
    this.draggedCard.set(null);
  }

  onCardDropped(event: CdkDragDrop<any>, targetZone: 'ACTIVE' | 'BENCH') {
    this.draggedCard.set(null);
    const card = event.item.data as CardInstanceDto;
    if (!card) return;

    if (!this.isMyTurn()) return;

    if (targetZone === 'ACTIVE') {
      if (this.gameState()?.status === 'SETUP' && card.supertype === 'POKEMON' && card.subtypes.includes('Basic')) {
        this.selectActive(card.instanceId);
      } else if (this.gameState()?.status === 'ACTIVE' && card.supertype === 'POKEMON' && this.isOnBench(card.instanceId)) {
        this.selectActive(card.instanceId);
      }
    } else if (targetZone === 'BENCH') {
      if (card.supertype === 'POKEMON' && card.subtypes.includes('Basic') && this.isInHand(card.instanceId)) {
        this.playPokemon(card.instanceId);
      }
    }
  }

  onCardDroppedOnPokemon(event: CdkDragDrop<any>, targetPokemon: CardInstanceDto) {
    this.draggedCard.set(null);
    const card = event.item.data as CardInstanceDto;
    const snap = this.gameState();
    if (!card || !snap || !this.isMyTurn()) return;

    if (card.supertype === 'ENERGY' && this.isInHand(card.instanceId)) {
      this.webSocketService.sendAction(this.gameId, 'ATTACH_ENERGY', this.playerId, card.instanceId, targetPokemon.instanceId);
    } else if (card.supertype === 'POKEMON' && !card.subtypes.includes('Basic') && this.isInHand(card.instanceId)) {
      const isMega = card.subtypes.includes('MEGA') ||
        card.name.toLowerCase().includes('mega') ||
        card.name.startsWith('M ');
      if (isMega) {
        this.megaEvolutionCardName.set(card.name);
        this.showMegaAnimation.set(true);
        setTimeout(() => {
          this.showMegaAnimation.set(false);
        }, 3500);
      }
      this.webSocketService.sendAction(this.gameId, 'EVOLVE_POKEMON', this.playerId, card.instanceId, targetPokemon.instanceId);
      this.selectedCard.set(null);
    } else if (card.supertype === 'TRAINER' && this.isInHand(card.instanceId)) {
      const nameLower = card.name.toLowerCase();
      if (
        nameLower === 'potion' || 
        nameLower === 'hard charm' || 
        nameLower === 'muscle band' || 
        nameLower === 'team flare grunt' ||
        nameLower === 'evosoda' ||
        nameLower === 'super potion' ||
        nameLower === 'cassius' ||
        nameLower === 'switch'
      ) {
        this.webSocketService.sendAction(this.gameId, 'PLAY_TRAINER', this.playerId, card.instanceId, targetPokemon.instanceId);
      } else {
        this.webSocketService.sendAction(this.gameId, 'PLAY_TRAINER', this.playerId, card.instanceId);
      }
    }
  }
}
