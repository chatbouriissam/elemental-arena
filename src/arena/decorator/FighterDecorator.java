package arena.decorator;

import arena.composite.Combatant;
import arena.model.Faction;
import arena.model.FighterRole;
import arena.model.Weapon;
import arena.state.FighterState;

import java.util.List;

/**
 * Base decorator of the Decorator pattern.
 * Wraps a {@link Combatant} and delegates all calls to it so bonuses can be
 * stacked dynamically at runtime without modifying {@code Fighter}.
 *
 * <p>Notice that {@code self} is forwarded unchanged in turn/status methods so that
 * state transitions and burn damage still pass through the outermost decorator.</p>
 */
public abstract class FighterDecorator implements Combatant {
    protected final Combatant wrapped;

    protected FighterDecorator(Combatant wrapped) {
        if (wrapped == null) {
            throw new IllegalArgumentException("Wrapped combatant cannot be null.");
        }
        this.wrapped = wrapped;
    }

    public Combatant getWrapped() {
        return wrapped;
    }

    protected String appendBonus(String existing, String bonus) {
        if (existing == null || existing.isEmpty() || "None".equals(existing)) {
            return bonus;
        }
        return existing + ", " + bonus;
    }

    @Override
    public String getName() {
        return wrapped.getName();
    }

    @Override
    public Faction getFaction() {
        return wrapped.getFaction();
    }

    @Override
    public FighterRole getRole() {
        return wrapped.getRole();
    }

    @Override
    public Weapon getWeapon() {
        return wrapped.getWeapon();
    }

    @Override
    public int getHp() {
        return wrapped.getHp();
    }

    @Override
    public int getMaxHp() {
        return wrapped.getMaxHp();
    }

    @Override
    public int getAttack() {
        return wrapped.getAttack();
    }

    @Override
    public boolean isAlive() {
        return wrapped.isAlive();
    }

    @Override
    public boolean canAct() {
        return wrapped.canAct();
    }

    @Override
    public int takeDamage(int amount) {
        return wrapped.takeDamage(amount);
    }

    @Override
    public String applyBurn(Combatant self) {
        return wrapped.applyBurn(self);
    }

    @Override
    public String applyFreeze(Combatant self) {
        return wrapped.applyFreeze(self);
    }

    @Override
    public List<String> onTurnStart(Combatant self) {
        return wrapped.onTurnStart(self);
    }

    @Override
    public List<String> onTurnEnd(Combatant self) {
        return wrapped.onTurnEnd(self);
    }

    @Override
    public FighterState getState() {
        return wrapped.getState();
    }

    @Override
    public void setState(FighterState state) {
        wrapped.setState(state);
    }

    @Override
    public String getStateName() {
        return wrapped.getStateName();
    }

    @Override
    public boolean isFreezeImmune() {
        return wrapped.isFreezeImmune();
    }

    @Override
    public void setFreezeImmune(boolean immune) {
        wrapped.setFreezeImmune(immune);
    }

    @Override
    public boolean hasSharpWeapon() {
        return wrapped.hasSharpWeapon();
    }

    @Override
    public boolean hasShield() {
        return wrapped.hasShield();
    }

    @Override
    public boolean hasUsedTeamAttack() {
        return wrapped.hasUsedTeamAttack();
    }

    @Override
    public int getTeamAttackCooldown() {
        return wrapped.getTeamAttackCooldown();
    }

    @Override
    public void markTeamAttackUsed() {
        wrapped.markTeamAttackUsed();
    }

    @Override
    public void tickTeamAttackCooldown() {
        wrapped.tickTeamAttackCooldown();
    }

    @Override
    public String getBonusSummary() {
        return wrapped.getBonusSummary();
    }

    @Override
    public String toString() {
        return getName() + " [" + getHp() + "/" + getMaxHp() + " HP, " + getAttack()
                + " ATK, " + getStateName() + ", Bonuses: " + getBonusSummary() + "]";
    }
}
