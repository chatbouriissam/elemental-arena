package arena.model;

import arena.composite.Combatant;

/**
 * Represents an elemental weapon created by a faction factory.
 */
public class Weapon {
    private final String name;
    private final Faction faction;
    private final int baseAttack;

    public Weapon(String name, Faction faction, int baseAttack) {
        this.name = name;
        this.faction = faction;
        this.baseAttack = baseAttack;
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

    /**
     * Applies this weapon's elemental effect after a single attack hits a target.
     */
    public String applySingleAttackEffect(Combatant target) {
        return faction.applyElementalEffect(target);
    }

    @Override
    public String toString() {
        return name + " (" + faction.getDisplayName() + ", " + baseAttack + " ATK)";
    }
}
