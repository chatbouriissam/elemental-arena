package arena.composite;

import arena.model.Faction;
import arena.model.FighterRole;
import arena.model.Weapon;
import arena.state.FighterState;
import arena.state.NormalState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Leaf class of the Composite pattern representing a single fighter.
 */
public class Fighter implements Hero {
    public static final int TEAM_ATTACK_COOLDOWN = 2;

    private final String name;
    private final Faction faction;
    private final FighterRole role;
    private final Weapon weapon;
    private final int maxHp;
    private int hp;
    private FighterState state;
    private int teamAttackCooldown;
    private boolean teamAttackUsedThisTurn;
    private boolean freezeImmune;

    public Fighter(String name, Faction faction, FighterRole role, Weapon weapon) {
        this.name = name;
        this.faction = faction;
        this.role = role;
        this.weapon = weapon;
        this.maxHp = role.getMaxHp();
        this.hp = role.getMaxHp();
        this.state = new NormalState();
        this.teamAttackCooldown = 0;
        this.teamAttackUsedThisTurn = false;
        this.freezeImmune = false;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public Faction getFaction() {
        return faction;
    }

    @Override
    public FighterRole getRole() {
        return role;
    }

    @Override
    public Weapon getWeapon() {
        return weapon;
    }

    @Override
    public int getHp() {
        return hp;
    }

    @Override
    public int getMaxHp() {
        return maxHp;
    }

    @Override
    public int getAttack() {
        return weapon.getBaseAttack();
    }

    @Override
    public boolean isAlive() {
        return hp > 0;
    }

    @Override
    public boolean canAct() {
        return isAlive() && state.canAct();
    }

    @Override
    public int estimateDamage(int amount) {
        return Math.max(0, amount);
    }

    @Override
    public int takeDamage(int amount) {
        if (!isAlive()) {
            return 0;
        }
        int clampedIncoming = Math.max(0, amount);
        int actualDamage = Math.min(hp, clampedIncoming);
        hp -= actualDamage;
        return actualDamage;
    }

    @Override
    public String applyBurn(Hero self) {
        if (!isAlive()) {
            return "";
        }
        return state.applyBurn(self);
    }

    @Override
    public String applyFreeze(Hero self) {
        if (!isAlive()) {
            return "";
        }
        return state.applyFreeze(self);
    }

    @Override
    public List<String> onTurnStart() {
        return onTurnStart(this);
    }

    @Override
    public List<String> onTurnEnd() {
        return onTurnEnd(this);
    }

    @Override
    public List<String> onTurnStart(Hero self) {
        if (!isAlive()) {
            return Collections.emptyList();
        }
        String msg = state.onTurnStart(self);
        if (msg == null || msg.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> messages = new ArrayList<>();
        messages.add(msg);
        return messages;
    }

    @Override
    public List<String> onTurnEnd(Hero self) {
        if (!isAlive()) {
            return Collections.emptyList();
        }
        String msg = state.onTurnEnd(self);
        if (msg == null || msg.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> messages = new ArrayList<>();
        messages.add(msg);
        return messages;
    }

    @Override
    public FighterState getState() {
        return state;
    }

    @Override
    public void setState(FighterState state) {
        this.state = state;
    }

    @Override
    public String getStateName() {
        return isAlive() ? state.getName() : "Defeated";
    }

    @Override
    public boolean isFreezeImmune() {
        return freezeImmune;
    }

    @Override
    public void setFreezeImmune(boolean immune) {
        this.freezeImmune = immune;
    }

    @Override
    public boolean hasSharpWeapon() {
        return false;
    }

    @Override
    public boolean hasShield() {
        return false;
    }

    @Override
    public int getTeamAttackCooldown() {
        return teamAttackCooldown;
    }

    @Override
    public void markTeamAttackUsed() {
        this.teamAttackCooldown = TEAM_ATTACK_COOLDOWN;
        this.teamAttackUsedThisTurn = true;
    }

    @Override
    public void tickTeamAttackCooldown() {
        if (teamAttackUsedThisTurn) {
            teamAttackUsedThisTurn = false;
        } else if (teamAttackCooldown > 0) {
            teamAttackCooldown--;
        }
    }

    @Override
    public String getBonusSummary() {
        return "None";
    }

    @Override
    public String toString() {
        return name + " [" + hp + "/" + maxHp + " HP, " + getAttack() + " ATK, " + getStateName() + "]";
    }
}
