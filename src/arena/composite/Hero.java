package arena.composite;

import arena.model.FighterRole;
import arena.model.Weapon;
import arena.state.FighterState;

import java.util.List;

/**
 * Individual fighter contract extending {@link Combatant}.
 * Holds role, weapon, attack power, state, decorator bonuses, Storm cooldown,
 * and elemental status operations that do not apply to a whole {@link Team}.
 *
 * <p>The {@code self} parameter on status and turn methods preserves the outermost
 * decorator reference so state transitions and burn damage always pass through
 * any active decorators (e.g., {@code ShieldDecorator}).</p>
 */
public interface Hero extends Combatant {
    FighterRole getRole();

    Weapon getWeapon();

    int getAttack();

    /**
     * Estimates incoming damage after any active damage-reduction decorators,
     * without mutating HP.
     */
    int estimateDamage(int amount);

    FighterState getState();

    void setState(FighterState state);

    String getStateName();

    boolean isFreezeImmune();

    void setFreezeImmune(boolean immune);

    boolean hasSharpWeapon();

    boolean hasShield();

    int getTeamAttackCooldown();

    void markTeamAttackUsed();

    void tickTeamAttackCooldown();

    String getBonusSummary();

    String applyBurn(Hero self);

    String applyFreeze(Hero self);

    List<String> onTurnStart(Hero self);

    List<String> onTurnEnd(Hero self);

    default String applyBurn() {
        return applyBurn(this);
    }

    default String applyFreeze() {
        return applyFreeze(this);
    }
}
