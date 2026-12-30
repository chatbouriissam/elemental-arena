package arena.factory;

import arena.composite.Fighter;
import arena.model.Faction;
import arena.model.FighterRole;
import arena.model.Weapon;

/**
 * Concrete factory of the Abstract Factory pattern for the Fire faction.
 */
public class FireFactory implements FactionFactory {

    @Override
    public Faction getFaction() {
        return Faction.FIRE;
    }

    @Override
    public Weapon createWarriorWeapon() {
        return new Weapon("Flame Sword", Faction.FIRE, FighterRole.WARRIOR.getBaseAttack());
    }

    @Override
    public Weapon createMageWeapon() {
        return new Weapon("Pyre Staff", Faction.FIRE, FighterRole.MAGE.getBaseAttack());
    }

    @Override
    public Fighter createWarrior() {
        return new Fighter("Fire Warrior", Faction.FIRE, FighterRole.WARRIOR, createWarriorWeapon());
    }

    @Override
    public Fighter createMage() {
        return new Fighter("Fire Mage", Faction.FIRE, FighterRole.MAGE, createMageWeapon());
    }
}
