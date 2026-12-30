package arena.composite;

import arena.model.Faction;
import arena.model.FighterRole;
import arena.model.Weapon;

import java.util.List;

/**
 * Component interface of the Composite pattern.
 * Both an individual {@link Fighter} (leaf) and a {@link Team} (composite)
 * implement this interface so actions like a team attack can target them uniformly.
 *
 * <p>Uses the "transparent" Composite style so decorators and teams can pass
 * around {@code Combatant} references without downcasting.</p>
 */
public interface Combatant {
    String getName();

    Faction getFaction();

    FighterRole getRole();

    Weapon getWeapon();

    int getHp();

    int getMaxHp();

    int getAttack();

    boolean isAlive();

    boolean canAct();

    /**
     * Inflicts damage on this combatant.
     *
     * @param amount raw incoming damage
     * @return actual damage taken after reductions and HP clamping
     */
    int takeDamage(int amount);

    String applyBurn();

    String applyFreeze();

    List<String> onTurnStart();

    List<String> onTurnEnd();

    String getStateName();

    boolean isFreezeImmune();

    void setFreezeImmune(boolean immune);

    boolean hasSharpWeapon();

    boolean hasShield();

    boolean hasUsedTeamAttack();

    void markTeamAttackUsed();

    String getBonusSummary();
}
