package com.team.pokemontcg.engine.chain;

import com.team.pokemontcg.engine.model.Attack;
import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.CardInstance;

import java.util.ArrayList;
import java.util.List;

public class AttackContext {
    private final BoardState board;
    private final String attackerPlayerId;
    private final CardInstance attacker;
    private final CardInstance defender;
    private final Attack attack;

    private int baseDamage;
    private int calculatedDamage;
    private boolean isCanceled = false;
    private final List<String> logs = new ArrayList<>();

    public AttackContext(BoardState board, String attackerPlayerId, CardInstance attacker, CardInstance defender, Attack attack) {
        this.board = board;
        this.attackerPlayerId = attackerPlayerId;
        this.attacker = attacker;
        this.defender = defender;
        this.attack = attack;
        this.baseDamage = attack.baseDamage();
        this.calculatedDamage = attack.baseDamage();
    }

    public BoardState getBoard() {
        return board;
    }

    public String getAttackerPlayerId() {
        return attackerPlayerId;
    }

    public CardInstance getAttacker() {
        return attacker;
    }

    public CardInstance getDefender() {
        return defender;
    }

    public Attack getAttack() {
        return attack;
    }

    public int getBaseDamage() {
        return baseDamage;
    }

    public void setBaseDamage(int baseDamage) {
        this.baseDamage = baseDamage;
    }

    public int getCalculatedDamage() {
        return calculatedDamage;
    }

    public void setCalculatedDamage(int calculatedDamage) {
        this.calculatedDamage = Math.max(0, calculatedDamage);
    }

    public void addCalculatedDamage(int amount) {
        this.calculatedDamage = Math.max(0, this.calculatedDamage + amount);
    }

    public boolean isCanceled() {
        return isCanceled;
    }

    public void setCanceled(boolean canceled) {
        isCanceled = canceled;
    }

    public List<String> getLogs() {
        return logs;
    }

    public void addLog(String log) {
        this.logs.add(log);
    }
}
