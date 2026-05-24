import { Component, signal, computed, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';

  interface MockCard {
    instanceId: string;
    name: string;
    supertype: string; // 'POKEMON' | 'ENERGY' | 'TRAINER'
    subtypes: string[]; // ['Basic'] | ['Stage 1'] | ['Item'] | ['Supporter']
    imageUrl: string;
    hp?: number;
    remainingHp?: number;
    energyAttachedCount: number;
    activeEffects?: string[];
  }

  @Component({
    selector: 'app-tutorial',
    standalone: true,
    imports: [CommonModule],
    templateUrl: './tutorial.component.html',
    styleUrl: './tutorial.component.css'
  })
  export class TutorialComponent {
    private router = inject(Router);

    currentStep = signal<number>(0);
    activeTab = signal<'lesson' | 'tactics'>('lesson');

    // Simulated state signals
    hand = signal<MockCard[]>([]);
    playerActive = signal<MockCard | null>(null);
    benchCards = signal<MockCard[]>([]);
    opponentHp = signal<number>(60);
    playerPrizesCount = signal<number>(1); // Simulating final winning prize draw
    hasEnergyAttached = signal<boolean>(false);

    // Coin Flip State Signals for Tutorial (makes it interactive)
    activeCoinFlip = signal<any | null>(null);
    coinSpinState = signal<'idle' | 'spinning' | 'heads' | 'tails'>('idle');
    showCoinOverlay = signal<boolean>(false);

    constructor() {
      this.setupStep0Mulligan();
    }

    // 1. Initial State: Step 0 (Mulligan Hand)
    setupStep0Mulligan() {
      this.currentStep.set(0);
      this.playerActive.set(null);
      this.benchCards.set([]);
      this.opponentHp.set(60);
      this.playerPrizesCount.set(1);
      this.hasEnergyAttached.set(false);
      this.showCoinOverlay.set(false);
      this.activeCoinFlip.set(null);

      // Hand with zero Basic Pokémon (only evolution and energies)
      this.hand.set([
        { instanceId: 'e1', name: 'Energía Rayo', supertype: 'ENERGY', subtypes: [], imageUrl: '', energyAttachedCount: 0, activeEffects: [] },
        { instanceId: 'e2', name: 'Energía Agua', supertype: 'ENERGY', subtypes: [], imageUrl: '', energyAttachedCount: 0, activeEffects: [] },
        { instanceId: 'p2', name: 'Raichu', supertype: 'POKEMON', subtypes: ['Stage 1'], imageUrl: '', energyAttachedCount: 0, activeEffects: [] }
      ]);
    }

    // 2. Mulligan Shuffle: transitions to Step 1 (Normal Hand)
    executeMulliganShuffle() {
      this.currentStep.set(1);
      // Draw a new hand that contains a Basic Pokémon (Pikachu)
      this.hand.set([
        { instanceId: 'p1', name: 'Pikachu', supertype: 'POKEMON', subtypes: ['Basic'], imageUrl: '', energyAttachedCount: 0, activeEffects: [] },
        { instanceId: 'e1', name: 'Energía Rayo', supertype: 'ENERGY', subtypes: [], imageUrl: '', energyAttachedCount: 0, activeEffects: [] },
        { instanceId: 'p2', name: 'Raichu', supertype: 'POKEMON', subtypes: ['Stage 1'], imageUrl: '', energyAttachedCount: 0, activeEffects: [] }
      ]);
    }

    // 3. Play Active Pikachu
    playActivePikachu(instanceId: string) {
      const card = this.hand().find(c => c.instanceId === instanceId);
      if (!card) return;

      this.playerActive.set({
        ...card,
        hp: 60,
        remainingHp: 60,
        activeEffects: []
      });

      // Remove from hand
      this.hand.update(cards => cards.filter(c => c.instanceId !== instanceId));
    }

    // 4. Attach Energy to Active Pikachu
    attachEnergyToActive() {
      const active = this.playerActive();
      if (!active) return;

      // Check if an energy card exists in hand
      const hasEnergy = this.hand().some(c => c.supertype === 'ENERGY');
      if (!hasEnergy) return;

      // Attach lightning energy
      this.playerActive.set({
        ...active,
        energyAttachedCount: active.energyAttachedCount + 1
      });

      // Remove first energy card found in hand
      this.hand.update(cards => {
        const idx = cards.findIndex(c => c.supertype === 'ENERGY');
        if (idx !== -1) {
          return [...cards.slice(0, idx), ...cards.slice(idx + 1)];
        }
        return cards;
      });

      this.hasEnergyAttached.set(true);
    }

    // 5. Evolve Pikachu to Raichu
    evolveActiveToRaichu() {
      const active = this.playerActive();
      if (!active) return;

      // Check if Raichu card is in hand
      const hasRaichu = this.hand().some(c => c.name === 'Raichu');
      if (!hasRaichu) return;

      // Evolve to Raichu
      this.playerActive.set({
        instanceId: 'p2_evolved',
        name: 'Raichu',
        supertype: 'POKEMON',
        subtypes: ['Stage 1'],
        imageUrl: '',
        hp: 90,
        remainingHp: 90,
        energyAttachedCount: active.energyAttachedCount,
        activeEffects: []
      });

      // Remove Raichu card from hand
      this.hand.update(cards => cards.filter(c => c.name !== 'Raichu'));
    }

    // 6. Simulate Attack & Opponent Counterattack
    simulateAttack() {
      // Inflict 60 damage to Chespin -> Knockout
      this.opponentHp.set(0);

      // Opponent counterattacks with Treecko, applying Poison and Confusion to Raichu
      setTimeout(() => {
        // Opponent promotes Treecko
        this.opponentHp.set(50); // Treecko HP

        const active = this.playerActive();
        if (active) {
          this.playerActive.set({
            ...active,
            remainingHp: Math.max(10, (active.remainingHp || 90) - 20),
            activeEffects: ['CONFUSION', 'POISON']
          });
        }

        // Advance to step 5 (Condiciones Especiales)
        this.currentStep.set(5);

        // Automatically trigger a simulated between-turns coin flip for Confusion/Poison check
        setTimeout(() => {
          this.triggerCoinFlipAnimation({
            playerId: 'player',
            reason: 'CONFUSION_CHECK',
            isHeads: false,
            timestamp: Date.now()
          });
        }, 1200);
      }, 1800);
    }

    // 7. Retreat Active Pokémon (cures conditions)
    retreatActivePokemon() {
      const active = this.playerActive();
      const bench = this.benchCards();
      if (!active || bench.length === 0) return;

      const targetBench = bench[0];

      // Clean special conditions on Raichu
      const curedActive = {
        ...active,
        activeEffects: []
      };

      // Froakie becomes active and Raichu moves cured to the bench
      this.playerActive.set({
        ...targetBench,
        hp: 60,
        remainingHp: 60,
        activeEffects: []
      });
      this.benchCards.set([curedActive]);

      // Prizes Count = 0 (Wins match)
      this.playerPrizesCount.set(0);

      // Advance to final victory step (Step 6)
      this.currentStep.set(6);
    }

    // Coin Flip Simulation Methods
    triggerCoinFlipAnimation(flip: any) {
      this.activeCoinFlip.set(flip);
      this.showCoinOverlay.set(true);
      this.coinSpinState.set('spinning');

      setTimeout(() => {
        this.coinSpinState.set(flip.isHeads ? 'heads' : 'tails');

        setTimeout(() => {
          this.coinSpinState.set('idle');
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
      return 'Tu Pokémon chequea si puede atacar (CONFUNDIDO)';
    }

    // Navigation and step helpers
    goToNextStep() {
      const next = this.currentStep() + 1;
      if (next < 7) {
        this.currentStep.set(next);

        // Perform step-specific mock data setups
        if (next === 2) {
          // Draw 1 card at start of phase 2
          this.benchCards.set([
            { instanceId: 'b1', name: 'Froakie', supertype: 'POKEMON', subtypes: ['Basic'], imageUrl: '', energyAttachedCount: 0, activeEffects: [] }
          ]);
        }
      }
    }

    getEnergyArray(count: number): number[] {
      return Array(count).fill(0);
    }

    getPlayerPrizes(count: number): number[] {
      return Array(count).fill(0);
    }

    getSupertypeIcon(card: MockCard): string {
      if (card.supertype === 'POKEMON') return '🦁';
      if (card.supertype === 'ENERGY') return '🔋';
      return '🧪';
    }

    exitTutorial() {
      this.router.navigate(['/dashboard']);
    }

    getStepTitle(): string {
      const titles = [
        'Paso 1: ¿Qué es un Mulligan y la Mano Inicial?',
        'Paso 2: Colocar tu Pokémon Activo y Banca',
        'Paso 3: Robar Carta y Unir Energía (Regla de Oro)',
        'Paso 4: El Poder de la Evolución',
        'Paso 5: Secuencia de Ataque e Impacto',
        'Paso 6: Condiciones Especiales en Acción',
        'Paso 7: Condiciones de Victoria Declaradas'
      ];
      return titles[this.currentStep()];
    }

    getStepExplanation(): string {
      const explanations = [
        `Al comienzo de una partida de Pokémon TCG, cada jugador roba <strong>7 cartas</strong> de su mazo. 
        Para poder jugar, <strong>debes tener al menos 1 Pokémon Básico</strong> en tu mano inicial.<br><br>
        Si no tienes ninguno (como en este caso, donde sólo tienes energías y un Raichu de Fase 1), debes <strong>declarar Mulligan</strong>: 
        muestras tu mano al oponente, la barajas de nuevo en tu mazo y robas 7 nuevas cartas. 
        <em>¡Ten cuidado! Por cada Mulligan que declares, tu rival puede elegir robar 1 carta adicional.</em>`,

        `¡Excelente! Has vuelto a barajar y ahora tienes a <strong>Pikachu (Pokémon Básico)</strong> en tu mano.<br><br>
        Haz click en <strong>"Colocar Activo"</strong> para mover a Pikachu al espacio de Pokémon Activo. 
        Este será el Pokémon que luchará y recibirá los ataques. 
        Los demás Pokémon básicos que robes los podrás colocar en tu <strong>Banca</strong> (puedes tener hasta 5 Pokémon de reserva listos en la banca).`,

        `¡Tu turno ha comenzado! Lo primero que haces es <strong>robar 1 carta</strong> del mazo.<br><br>
        Ahora estás en la <strong>Fase Principal</strong>. Una de las acciones más importantes es adjuntar energías. 
        <strong>Regla de Oro: Sólo puedes unir 1 carta de Energía por turno</strong> a cualquiera de tus Pokémon en juego (Activo o Banca).<br><br>
        Haz click en <strong>"Unir a Pikachu"</strong> en tu carta de Energía Rayo para prepararlo para atacar.`,

        `¡Excelente! Tus Pokémon pueden volverse más fuertes a través de la <strong>Evolución</strong>. 
        Si un Pokémon básico (como Pikachu) ha estado en juego durante al menos 1 turno completo, puedes jugar su evolución desde tu mano sobre él.<br><br>
        Haz click en <strong>"Evolucionar"</strong> en el Raichu de tu mano. 
        Esto conservará todas las energías adjuntadas previamente pero aumentará significativamente su HP máximo y la potencia de sus ataques.`,

        `¡Es el momento del combate! Tu Raichu activo tiene suficiente energía para desatar su ataque <strong>Thunderbolt (Impactrueno)</strong>.<br><br>
        Haz click en el botón de ataque <strong>"⚡ ¡ATACAR CON RAICHU!"</strong> a continuación para atacar al Chespin activo del rival. 
        Esto infligirá 60 puntos de daño y noqueará a Chespin.`,

        `¡Cuidado! El rival ha promovido a <strong>Treecko</strong>, quien nos ha contraatacado dejándonos **Confundidos (Confusion)** y **Envenenados (Poison)** simultáneamente.<br><br>
        * **Confundido**: La carta se gira 180° boca abajo. Si intentas atacar, debes lanzar una moneda. ¡Si sale cruz, el ataque falla y te haces 30 puntos de daño a ti mismo!
        * **Envenenado**: Colocas un marcador de veneno. Entre turnos, tu Pokémon recibe 10 puntos de daño automáticamente.<br><br>
        **Cómo curarse**: Al moverte a la Banca (retirarte o usar cartas de cambio) o al Evolucionar, **todas las condiciones especiales desaparecen**. 
        Como ya atacaste, haz click en <strong>"RETIRAR POKÉMON"</strong> para curar a Raichu enviándolo a la banca y sacando a Froakie al combate.`,

        `¡Increíble! Al retirar a tu Raichu a la banca, todas las condiciones especiales se han **eliminado visual y lógicamente**.<br><br>
        Además, gracias al gran combate que hiciste, has reclamado tu última **Carta de Premio** (en una partida oficial reclamarías 1 premio por cada KO normal, y necesitas reclamar las 6 cartas de premio para ganar).<br><br>
        ¡Has completado exitosamente la Academia de Entrenadores! Explora la pestaña <strong>"Estrategias Pro"</strong> arriba a la derecha para ver consejos competitivos avanzados.`
      ];
      return explanations[this.currentStep()];
    }

    energyInHand(): number {
      return this.hand().filter(c => c.supertype === 'ENERGY').length;
    }
  }
   