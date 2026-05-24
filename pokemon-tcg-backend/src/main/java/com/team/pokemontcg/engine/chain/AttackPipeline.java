package com.team.pokemontcg.engine.chain;

import com.team.pokemontcg.dto.CoinFlipResult;
import com.team.pokemontcg.engine.CoinService;
import com.team.pokemontcg.engine.DamageCalculator;
import com.team.pokemontcg.engine.model.CardInstance;
import com.team.pokemontcg.engine.model.StatusEffect;


import java.util.ArrayList;
import java.util.List;

public class AttackPipeline {

    private final List<AttackStep> steps = new ArrayList<>();
    private final CoinService coinService;
    private final DamageCalculator damageCalculator;

    public AttackPipeline(CoinService coinService, DamageCalculator damageCalculator) {
        this.coinService = coinService;
        this.damageCalculator = damageCalculator;
        initializeSteps();
    }

    private void initializeSteps() {
        // Step 1: EnergyRequirementStep
        steps.add((context, chain) -> {
            context.addLog("Paso 1: Validación de requisitos de energía.");
            // Re-verification of energy requirement is already handled by RuleValidator, but logged here.
            chain.next(context);
        });

        // Step 2: ConfusionCheckStep
        steps.add((context, chain) -> {
            context.addLog("Paso 2: Chequeo de confusión.");
            CardInstance attacker = context.getAttacker();
            if (attacker.hasStatus(StatusEffect.CONFUSION)) {
                context.addLog("El Pokémon atacante está confundido. Lanzando moneda...");
                boolean coinFlip = coinService.flip();
                if (context.getBoard() != null) {
                    context.getBoard().setLastCoinFlip(new CoinFlipResult(
                        context.getAttackerPlayerId(), "CONFUSION_CHECK", coinFlip, System.currentTimeMillis()
                    ));
                }
                if (!coinFlip) { // Cruz (tails) -> attack fails and attacker takes 3 counters
                    context.addLog("Cruz! El ataque falla y el atacante recibe 3 contadores de daño.");
                    attacker.addDamageCounters(3);
                    context.setCanceled(true);
                    return; // Terminates the attack chain immediately
                } else {
                    context.addLog("Cara! El Pokémon supera la confusión y ataca.");
                }
            }
            chain.next(context);
        });

        // Step 3: TargetSelectionStep
        steps.add((context, chain) -> {
            context.addLog("Paso 3: Selección de objetivos.");
            // By default, the target is the active opponent Pokemon, which is already set in context.
            chain.next(context);
        });

        // Step 4: PreRequisitesStep
        steps.add((context, chain) -> {
            context.addLog("Paso 4: Ejecución de requisitos previos.");
            // Handle standard prerequisites from specific attacks if applicable (e.g. flipping coins to proceed)
            String effectId = context.getAttack().effectStrategyId();
            
            // Example: flip coin prerequisite for double damage or attack check
            if ("FLIP_COIN_FAIL".equalsIgnoreCase(effectId)) {
                context.addLog("El ataque exige lanzar moneda. Lanzando...");
                boolean coinFlip = coinService.flip();
                if (context.getBoard() != null) {
                    context.getBoard().setLastCoinFlip(new CoinFlipResult(
                        context.getAttackerPlayerId(), "ATTACK_EFFECT", coinFlip, System.currentTimeMillis()
                    ));
                }
                if (!coinFlip) {
                    context.addLog("Cruz! El ataque no causa daño ni efectos.");
                    context.setCalculatedDamage(0);
                    context.setCanceled(true);
                    return;
                } else {
                    context.addLog("Cara! El ataque continúa.");
                }
            }
            
            chain.next(context);
        });


        // Step 5: PreDamageModifiersStep
        steps.add((context, chain) -> {
            context.addLog("Paso 5: Modificadores previos al daño.");
            // Currently handled in the damage calculator formula
            chain.next(context);
        });

        // Step 6: DamageCalculationStep
        steps.add((context, chain) -> {
            context.addLog("Paso 6: Cálculo y aplicación del daño.");
            if (!context.isCanceled() && context.getBaseDamage() > 0) {
                int finalDamage = damageCalculator.calculateDamage(
                    context.getAttacker(),
                    context.getDefender(),
                    context.getAttack(),
                    context.getBoard()
                );
                context.setCalculatedDamage(finalDamage);
                
                // Place 1 damage counter for every 10 points
                int countersToAdd = finalDamage / 10;
                context.getDefender().addDamageCounters(countersToAdd);
                context.addLog("El ataque inflige " + finalDamage + " puntos de daño (" + countersToAdd + " contadores) sobre " + context.getDefender().getTemplate().name() + ".");
            } else {
                context.addLog("No se aplica daño en este ataque.");
            }
            chain.next(context);
        });

        // Step 7: PostDamageEffectsStep
        steps.add((context, chain) -> {
            context.addLog("Paso 7: Aplicación de efectos posteriores al daño.");
            if (!context.isCanceled()) {
                String effectId = context.getAttack().effectStrategyId();
                CardInstance defender = context.getDefender();
                
                // Standard status inflections based on attack effects
                if ("APPLY_POISON".equalsIgnoreCase(effectId)) {
                    defender.applyStatus(StatusEffect.POISON);
                    context.addLog(defender.getTemplate().name() + " ahora está Envenenado.");
                } else if ("APPLY_PARALYSIS".equalsIgnoreCase(effectId)) {
                    defender.applyStatus(StatusEffect.PARALYSIS);
                    context.addLog(defender.getTemplate().name() + " ahora está Paralizado.");
                } else if ("APPLY_SLEEP".equalsIgnoreCase(effectId)) {
                    defender.applyStatus(StatusEffect.SLEEP);
                    context.addLog(defender.getTemplate().name() + " ahora está Dormido.");
                } else if ("APPLY_CONFUSION".equalsIgnoreCase(effectId)) {
                    defender.applyStatus(StatusEffect.CONFUSION);
                    context.addLog(defender.getTemplate().name() + " ahora está Confundido.");
                }
            }
            chain.next(context);
        });
    }

    public void execute(AttackContext context) {
        new AttackStepChainImpl(0).next(context);
    }

    private class AttackStepChainImpl implements AttackStepChain {
        private final int index;

        public AttackStepChainImpl(int index) {
            this.index = index;
        }

        @Override
        public void next(AttackContext context) {
            if (index < steps.size() && !context.isCanceled()) {
                AttackStep step = steps.get(index);
                step.process(context, new AttackStepChainImpl(index + 1));
            }
        }
    }
}
