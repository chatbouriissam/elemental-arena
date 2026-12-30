package arena.decorator;

import arena.composite.Combatant;

/**
 * Concrete decorator that increases a fighter's attack power by +8.
 * Can be applied at most once per fighter and stacks with {@link ShieldDecorator}.
 */
public class SharpWeaponDecorator extends FighterDecorator {
    public static final int ATTACK_BONUS = 8;

    public SharpWeaponDecorator(Combatant wrapped) {
        super(wrapped);
        if (wrapped.hasSharpWeapon()) {
            throw new IllegalStateException(wrapped.getName() + " already has a Sharp Weapon.");
        }
    }

    @Override
    public int getAttack() {
        return wrapped.getAttack() + ATTACK_BONUS;
    }

    @Override
    public boolean hasSharpWeapon() {
        return true;
    }

    @Override
    public String getBonusSummary() {
        return appendBonus(wrapped.getBonusSummary(), "Sharp Weapon (+8 ATK)");
    }
}
