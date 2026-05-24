import { TestBed } from '@angular/core/testing';
import { vi, describe, it, expect, beforeEach } from 'vitest';
import { TutorialComponent } from './tutorial.component';
import { Router } from '@angular/router';

describe('TutorialComponent', () => {
  let routerMock: any;

  beforeEach(async () => {
    routerMock = {
      navigate: vi.fn()
    };

    await TestBed.configureTestingModule({
      imports: [TutorialComponent],
      providers: [
        { provide: Router, useValue: routerMock }
      ]
    }).compileComponents();
  });

  it('should successfully instantiate the component and initialize at step 0', () => {
    const fixture = TestBed.createComponent(TutorialComponent);
    const component = fixture.componentInstance;
    expect(component).toBeTruthy();
    expect(component.currentStep()).toBe(0);
    expect(component.playerActive()).toBeNull();
  });

  it('should transition to step 1 upon executing Mulligan shuffle', () => {
    const fixture = TestBed.createComponent(TutorialComponent);
    const component = fixture.componentInstance;
    component.executeMulliganShuffle();
    expect(component.currentStep()).toBe(1);
    expect(component.hand().some(c => c.name === 'Pikachu')).toBe(true);
  });

  it('should place Pikachu as active Pokémon upon selection', () => {
    const fixture = TestBed.createComponent(TutorialComponent);
    const component = fixture.componentInstance;
    component.executeMulliganShuffle();
    component.playActivePikachu('p1');
    expect(component.playerActive()?.name).toBe('Pikachu');
  });

  it('should attach energy to Pikachu and increment energy attached count', () => {
    const fixture = TestBed.createComponent(TutorialComponent);
    const component = fixture.componentInstance;
    component.executeMulliganShuffle();
    component.playActivePikachu('p1');
    component.attachEnergyToActive();
    expect(component.playerActive()?.energyAttachedCount).toBe(1);
    expect(component.hasEnergyAttached()).toBe(true);
  });

  it('should evolve Pikachu to Raichu and keep attached energies', () => {
    const fixture = TestBed.createComponent(TutorialComponent);
    const component = fixture.componentInstance;
    component.executeMulliganShuffle();
    component.playActivePikachu('p1');
    component.attachEnergyToActive();
    component.evolveActiveToRaichu();
    expect(component.playerActive()?.name).toBe('Raichu');
    expect(component.playerActive()?.energyAttachedCount).toBe(1);
  });

  it('should change opponent HP to 0 upon attack simulation', () => {
    const fixture = TestBed.createComponent(TutorialComponent);
    const component = fixture.componentInstance;
    component.executeMulliganShuffle();
    component.playActivePikachu('p1');
    component.simulateAttack();
    expect(component.opponentHp()).toBe(0);
  });

  // ==========================================
  // EDGE CASES / CASOS BORDE
  // ==========================================

  it('should do nothing if playActivePikachu is called with an invalid card ID', () => {
    const fixture = TestBed.createComponent(TutorialComponent);
    const component = fixture.componentInstance;
    component.executeMulliganShuffle();
    const initialHandSize = component.hand().length;
    
    component.playActivePikachu('invalid-id');
    
    expect(component.playerActive()).toBeNull();
    expect(component.hand().length).toBe(initialHandSize);
  });

  it('should do nothing if attachEnergyToActive is called but no active Pokemon is set', () => {
    const fixture = TestBed.createComponent(TutorialComponent);
    const component = fixture.componentInstance;
    component.executeMulliganShuffle();
    
    component.attachEnergyToActive();
    
    expect(component.playerActive()).toBeNull();
    expect(component.hasEnergyAttached()).toBe(false);
  });

  it('should not attach energy if there is no energy card in the hand', () => {
    const fixture = TestBed.createComponent(TutorialComponent);
    const component = fixture.componentInstance;
    component.executeMulliganShuffle();
    component.playActivePikachu('p1'); // Plays Pikachu

    // Manually filter out energies from hand
    component.hand.update(cards => cards.filter(c => c.supertype !== 'ENERGY'));
    const handSizeBefore = component.hand().length;

    component.attachEnergyToActive();

    // Energy should NOT be attached
    expect(component.playerActive()?.energyAttachedCount).toBe(0);
    expect(component.hasEnergyAttached()).toBe(false);
    expect(component.hand().length).toBe(handSizeBefore); // Hand unchanged
  });

  it('should do nothing if evolveActiveToRaichu is called but no active Pokemon is set', () => {
    const fixture = TestBed.createComponent(TutorialComponent);
    const component = fixture.componentInstance;
    component.executeMulliganShuffle();
    
    component.evolveActiveToRaichu();
    
    expect(component.playerActive()).toBeNull();
  });

  it('should not evolve Pikachu if Raichu card is not in the hand', () => {
    const fixture = TestBed.createComponent(TutorialComponent);
    const component = fixture.componentInstance;
    component.executeMulliganShuffle();
    component.playActivePikachu('p1'); // Plays Pikachu

    // Manually filter out Raichu from hand
    component.hand.update(cards => cards.filter(c => c.name !== 'Raichu'));
    
    component.evolveActiveToRaichu();

    // Pikachu should NOT evolve
    expect(component.playerActive()?.name).toBe('Pikachu');
  });

  it('should not advance currentStep beyond step 6', () => {
    const fixture = TestBed.createComponent(TutorialComponent);
    const component = fixture.componentInstance;
    
    // Set step to 6 directly
    component.currentStep.set(6);
    
    component.goToNextStep();
    
    expect(component.currentStep()).toBe(6);
  });

  it('should successfully apply Special Conditions and clear them upon retreating', () => {
    const fixture = TestBed.createComponent(TutorialComponent);
    const component = fixture.componentInstance;
    
    vi.useFakeTimers();
    
    component.executeMulliganShuffle();
    component.playActivePikachu('p1');
    component.attachEnergyToActive();
    component.evolveActiveToRaichu();
    
    // Setup Froakie in bench
    component.currentStep.set(1);
    component.goToNextStep(); // advances to step 2 and sets Froakie in bench
    
    // Set step to 4 to simulate attack
    component.currentStep.set(4);
    component.simulateAttack();
    expect(component.opponentHp()).toBe(0);
    
    // Fast-forward timers for the counterattack (1800ms)
    vi.advanceTimersByTime(1900);
    
    // Raichu should now be Confused and Poisoned
    expect(component.currentStep()).toBe(5);
    expect(component.playerActive()?.activeEffects).toContain('CONFUSION');
    expect(component.playerActive()?.activeEffects).toContain('POISON');
    
    // Retreat Raichu to the bench to cure it
    component.retreatActivePokemon();
    
    // Raichu should now be on the bench cured
    expect(component.currentStep()).toBe(6);
    expect(component.benchCards()[0].name).toBe('Raichu');
    expect(component.benchCards()[0].activeEffects?.length).toBe(0);
    
    // Froakie should be active
    expect(component.playerActive()?.name).toBe('Froakie');
    expect(component.playerPrizesCount()).toBe(0);
    
    vi.useRealTimers();
  });

  it('should navigate to dashboard upon exiting the tutorial', () => {
    const fixture = TestBed.createComponent(TutorialComponent);
    const component = fixture.componentInstance;
    
    component.exitTutorial();
    
    expect(routerMock.navigate).toHaveBeenCalledWith(['/dashboard']);
  });
});
