package com.team.pokemontcg.engine.chain;

public interface AttackStep {
    void process(AttackContext context, AttackStepChain chain);
}
