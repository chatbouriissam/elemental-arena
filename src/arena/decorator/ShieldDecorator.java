package arena.decorator;

import arena.composite.Hero;

/**
 * Concrete decorator that reduces incoming damage by 8 (minimum 0).
 * Can be applied at most once per fighter and stacks with {@link SharpWeaponDecorator}.
 */
public class ShieldDecorator extends FighterDecorator {
    public static final int DAMAGE_REDUCTION = 8;

    public ShieldDecorator(Hero wrapped) {
        super(wrapped);
        if (wrapped.hasShield()) {
            throw new IllegalStateException(wrapped.getName() + " already has a Shield.");
        }
    }

    @Override
    public int estimateDamage(int amount) {
        return wrapped.estimateDamage(Math.max(0, amount - DAMAGE_REDUCTION));
    }

    @Override
    public int takeDamage(int amount) {
        int reduced = Math.max(0, amount - DAMAGE_REDUCTION);
        return wrapped.takeDamage(reduced);
    }

    @Override
    public boolean hasShield() {
        return true;
    }

    @Override
    public String getBonusSummary() {
        return appendBonus(wrapped.getBonusSummary(), "Shield (-8 DMG)");
    }
}
