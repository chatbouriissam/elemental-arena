package arena.composite;

import arena.model.Faction;
import arena.model.FighterRole;
import arena.model.Weapon;

import java.util.Collections;
import java.util.List;

/**
 * Leaf class of the Composite pattern representing a single fighter.
 */
public class Fighter implements Combatant {
    private final String name;
    private final Faction faction;
    private final FighterRole role;
    private final Weapon weapon;
    private final int maxHp;
    private int hp;
    private boolean usedTeamAttack;
    private boolean freezeImmune;

    public Fighter(String name, Faction faction, FighterRole role, Weapon weapon) {
        this.name = name;
        this.faction = faction;
        this.role = role;
        this.weapon = weapon;
        this.maxHp = role.getMaxHp();
        this.hp = role.getMaxHp();
        this.usedTeamAttack = false;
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
        return isAlive();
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
    public String applyBurn() {
        return name + " cannot be burned yet (State pattern pending).";
    }

    @Override
    public String applyFreeze() {
        return name + " cannot be frozen yet (State pattern pending).";
    }

    @Override
    public List<String> onTurnStart() {
        return Collections.emptyList();
    }

    @Override
    public List<String> onTurnEnd() {
        return Collections.emptyList();
    }

    @Override
    public String getStateName() {
        return "Normal";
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
    public boolean hasUsedTeamAttack() {
        return usedTeamAttack;
    }

    @Override
    public void markTeamAttackUsed() {
        this.usedTeamAttack = true;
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
