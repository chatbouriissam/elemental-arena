package arena.decorator;

import arena.composite.Hero;
import arena.model.Faction;
import arena.model.FighterRole;
import arena.model.Weapon;
import arena.state.FighterState;

import java.util.List;

/**
 * Base decorator of the Decorator pattern.
 * Wraps a {@link Hero} and delegates all calls to it so bonuses can be
 * stacked dynamically at runtime without modifying {@code Fighter}.
 *
 * <p>No-arg {@code onTurnStart()}, {@code onTurnEnd()}, {@code applyBurn()}, and
 * {@code applyFreeze()} pass {@code this} as {@code self} so that state transitions
 * and burn damage always travel through the outermost decorator.</p>
 */
public abstract class FighterDecorator implements Hero {
    protected final Hero wrapped;

    protected FighterDecorator(Hero wrapped) {
        if (wrapped == null) {
            throw new IllegalArgumentException("Wrapped hero cannot be null.");
        }
        this.wrapped = wrapped;
    }

    public Hero getWrapped() {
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
    public int estimateDamage(int amount) {
        return wrapped.estimateDamage(amount);
    }

    @Override
    public int takeDamage(int amount) {
        return wrapped.takeDamage(amount);
    }

    @Override
    public String applyBurn(Hero self) {
        return wrapped.applyBurn(self);
    }

    @Override
    public String applyFreeze(Hero self) {
        return wrapped.applyFreeze(self);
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
        return wrapped.onTurnStart(self);
    }

    @Override
    public List<String> onTurnEnd(Hero self) {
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
