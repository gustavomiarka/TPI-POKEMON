package com.team.pokemontcg.engine.model;

import java.util.List;

public record CardTemplate(
    String id,
    String name,
    CardType supertype,
    List<String> subtypes,
    int hp,
    List<EnergyType> types,
    EnergyType weaknessType,
    int weaknessMultiplier,
    EnergyType resistanceType,
    int resistanceValue,
    List<EnergyCost> retreatCost,
    List<Attack> attacks,
    String trainerEffectStrategyId,
    String imageUrl
) {
    public boolean isPokemon() {
        return supertype == CardType.POKEMON;
    }

    public boolean isEnergy() {
        return supertype == CardType.ENERGY;
    }

    public boolean isTrainer() {
        return supertype == CardType.TRAINER;
    }

    public boolean isBasicPokemon() {
        return isPokemon() && subtypes.contains("Basic");
    }

    public boolean isEvolution() {
        return isPokemon() && (subtypes.contains("Stage 1") || subtypes.contains("Stage 2") || subtypes.contains("MEGA") || subtypes.contains("Mega"));
    }

    public boolean isMega() {
        return isPokemon() && (subtypes.contains("MEGA") || subtypes.contains("Mega"));
    }

    public boolean isEx() {
        return isPokemon() && subtypes.contains("EX");
    }

    // Removed isAceSpec() as it's not applicable for XY1

    public boolean isBasicEnergy() {
        return isEnergy() && subtypes.contains("Basic");
    }
}
