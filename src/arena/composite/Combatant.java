package arena.composite;

import arena.model.Faction;
import arena.model.FighterRole;
import arena.model.Weapon;
import arena.state.FighterState;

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

    String applyBurn(Combatant self);

    String applyFreeze(Combatant self);

    List<String> onTurnStart(Combatant self);

    List<String> onTurnEnd(Combatant self);

    default String applyBurn() {
        return applyBurn(this);
    }

    default String applyFreeze() {
        return applyFreeze(this);
    }

    default List<String> onTurnStart() {
        return onTurnStart(this);
    }

    default List<String> onTurnEnd() {
        return onTurnEnd(this);
    }

    FighterState getState();

    void setState(FighterState state);

    String getStateName();

    boolean isFreezeImmune();

    void setFreezeImmune(boolean immune);

    boolean hasSharpWeapon();

    boolean hasShield();

    boolean hasUsedTeamAttack();

    int getTeamAttackCooldown();

    void markTeamAttackUsed();

    void tickTeamAttackCooldown();

    String getBonusSummary();
}
