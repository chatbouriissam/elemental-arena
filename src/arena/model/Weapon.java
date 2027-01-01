package arena.model;

import arena.composite.Hero;

/**
 * Represents an elemental weapon created by a faction factory.
 */
public class Weapon {
    private final String name;
    private final Faction faction;
    private final int baseAttack;
    private final ElementalEffect elementalEffect;

    public Weapon(String name, Faction faction, int baseAttack, ElementalEffect elementalEffect) {
        if (elementalEffect == null) {
            throw new IllegalArgumentException("Elemental effect cannot be null.");
        }
        this.name = name;
        this.faction = faction;
        this.baseAttack = baseAttack;
        this.elementalEffect = elementalEffect;
    }

    public String getName() {
        return name;
    }

    public Faction getFaction() {
        return faction;
    }

    public int getBaseAttack() {
        return baseAttack;
    }

    public ElementalEffect getElementalEffect() {
        return elementalEffect;
    }

    /**
     * Applies this weapon's elemental effect after a single attack hits a target.
     */
    public String applySingleAttackEffect(Hero target) {
        return elementalEffect.apply(target);
    }

    @Override
    public String toString() {
        return name + " (" + faction.getDisplayName() + ", " + baseAttack + " ATK)";
    }
}
