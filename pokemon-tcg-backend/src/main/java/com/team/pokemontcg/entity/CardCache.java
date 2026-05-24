package com.team.pokemontcg.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "card_cache")
public class CardCache {

    @Id
    @Column(length = 50)
    private String id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 20)
    private String supertype;

    @Column(length = 100)
    private String subtypes;

    private int hp;

    @Column(length = 50)
    private String types;

    @Column(name = "weakness_type", length = 50)
    private String weaknessType;

    @Column(name = "weakness_multiplier")
    private int weaknessMultiplier = 2;

    @Column(name = "resistance_type", length = 50)
    private String resistanceType;

    @Column(name = "resistance_value")
    private int resistanceValue = 0;

    @Lob
    @Column(name = "retreat_cost_json")
    private String retreatCostJson;

    @Lob
    @Column(name = "attacks_json")
    private String attacksJson;

    @Column(name = "trainer_effect_strategy_id", length = 50)
    private String trainerEffectStrategyId;

    @Column(name = "image_url")
    private String imageUrl;

    @Column(name = "cached_at")
    private LocalDateTime cachedAt = LocalDateTime.now();

    public CardCache() {
    }

    public CardCache(String id, String name, String supertype, String subtypes, int hp, String types,
            String weaknessType, int weaknessMultiplier, String resistanceType, int resistanceValue,
            String retreatCostJson, String attacks_json, String trainerEffectStrategyId, String imageUrl) {
        this.id = id;
        this.name = name;
        this.supertype = supertype;
        this.subtypes = subtypes;
        this.hp = hp;
        this.types = types;
        this.weaknessType = weaknessType;
        this.weaknessMultiplier = weaknessMultiplier;
        this.resistanceType = resistanceType;
        this.resistanceValue = resistanceValue;
        this.retreatCostJson = retreatCostJson;
        this.attacksJson = attacks_json;
        this.trainerEffectStrategyId = trainerEffectStrategyId;
        this.imageUrl = imageUrl;
        this.cachedAt = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSupertype() {
        return supertype;
    }

    public void setSupertype(String supertype) {
        this.supertype = supertype;
    }

    public String getSubtypes() {
        return subtypes;
    }

    public void setSubtypes(String subtypes) {
        this.subtypes = subtypes;
    }

    public int getHp() {
        return hp;
    }

    public void setHp(int hp) {
        this.hp = hp;
    }

    public String getTypes() {
        return types;
    }

    public void setTypes(String types) {
        this.types = types;
    }

    public String getWeaknessType() {
        return weaknessType;
    }

    public void setWeaknessType(String weaknessType) {
        this.weaknessType = weaknessType;
    }

    public int getWeaknessMultiplier() {
        return weaknessMultiplier;
    }

    public void setWeaknessMultiplier(int weaknessMultiplier) {
        this.weaknessMultiplier = weaknessMultiplier;
    }

    public String getResistanceType() {
        return resistanceType;
    }

    public void setResistanceType(String resistanceType) {
        this.resistanceType = resistanceType;
    }

    public int getResistanceValue() {
        return resistanceValue;
    }

    public void setResistanceValue(int resistanceValue) {
        this.resistanceValue = resistanceValue;
    }

    public String getRetreatCostJson() {
        return retreatCostJson;
    }

    public void setRetreatCostJson(String retreatCostJson) {
        this.retreatCostJson = retreatCostJson;
    }

    public String getAttacksJson() {
        return attacksJson;
    }

    public void setAttacksJson(String attacksJson) {
        this.attacksJson = attacksJson;
    }

    public String getTrainerEffectStrategyId() {
        return trainerEffectStrategyId;
    }

    public void setTrainerEffectStrategyId(String trainerEffectStrategyId) {
        this.trainerEffectStrategyId = trainerEffectStrategyId;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public LocalDateTime getCachedAt() {
        return cachedAt;
    }

    public void setCachedAt(LocalDateTime cachedAt) {
        this.cachedAt = cachedAt;
    }
}
