package com.team.pokemontcg.engine.model;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class CardInstance {
    private final String instanceId;
    private final CardTemplate template;
    private final List<CardInstance> attachedEnergies = new ArrayList<>();
    private CardInstance attachedTool = null;
    private int damageCounters = 0;
    private final Map<StatusEffect, Integer> activeEffects = new EnumMap<>(StatusEffect.class);
    private CardInstance evolvedFrom = null;
    private int enteredPlayTurn = -1;

    public CardInstance(String instanceId, CardTemplate template) {
        this.instanceId = instanceId;
        this.template = template;
    }

    public int getEnteredPlayTurn() {
        return enteredPlayTurn;
    }

    public void setEnteredPlayTurn(int enteredPlayTurn) {
        this.enteredPlayTurn = enteredPlayTurn;
    }

    public String getInstanceId() {
        return instanceId;
    }

    public CardTemplate getTemplate() {
        return template;
    }

    public List<CardInstance> getAttachedEnergies() {
        return attachedEnergies;
    }

    public void attachEnergy(CardInstance energy) {
        this.attachedEnergies.add(energy);
    }

    public CardInstance getAttachedTool() {
        return attachedTool;
    }

    public void setAttachedTool(CardInstance attachedTool) {
        this.attachedTool = attachedTool;
    }

    public int getDamageCounters() {
        return damageCounters;
    }

    public void setDamageCounters(int damageCounters) {
        this.damageCounters = Math.max(0, damageCounters);
    }

    public void addDamageCounters(int amount) {
        this.damageCounters = Math.max(0, this.damageCounters + amount);
    }

    public Map<StatusEffect, Integer> getActiveEffects() {
        return activeEffects;
    }

    public boolean hasStatus(StatusEffect effect) {
        return activeEffects.containsKey(effect);
    }

    public void applyStatus(StatusEffect effect) {
        if (effect == StatusEffect.SLEEP || effect == StatusEffect.CONFUSION || effect == StatusEffect.PARALYSIS) {
            // These three are mutually exclusive. Apply the most recent one.
            activeEffects.remove(StatusEffect.SLEEP);
            activeEffects.remove(StatusEffect.CONFUSION);
            activeEffects.remove(StatusEffect.PARALYSIS);
        }
        activeEffects.put(effect, 0); // integer holds application turn or meta if needed
    }

    public void removeStatus(StatusEffect effect) {
        activeEffects.remove(effect);
    }

    public void clearAllStatus() {
        activeEffects.clear();
    }

    public CardInstance getEvolvedFrom() {
        return evolvedFrom;
    }

    public void setEvolvedFrom(CardInstance evolvedFrom) {
        this.evolvedFrom = evolvedFrom;
    }
    
    public int getHP() {
        return template.hp();
    }

    public int getRemainingHP() {
        return getHP() - (damageCounters * 10);
    }

    public boolean isKnockedOut() {
        return damageCounters * 10 >= getHP();
    }
}
