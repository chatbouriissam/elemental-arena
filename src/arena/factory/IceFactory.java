package arena.factory;

import arena.composite.Fighter;
import arena.model.Faction;
import arena.model.FighterRole;
import arena.model.Weapon;

/**
 * Concrete factory of the Abstract Factory pattern for the Ice faction.
 */
public class IceFactory implements FactionFactory {

    @Override
    public Faction getFaction() {
        return Faction.ICE;
    }

    @Override
    public Weapon createWarriorWeapon() {
        return new Weapon("Frost Axe", Faction.ICE, FighterRole.WARRIOR.getBaseAttack());
    }

    @Override
    public Weapon createMageWeapon() {
        return new Weapon("Glacier Wand", Faction.ICE, FighterRole.MAGE.getBaseAttack());
    }

    @Override
    public Fighter createWarrior() {
        return new Fighter("Ice Warrior", Faction.ICE, FighterRole.WARRIOR, createWarriorWeapon());
    }

    @Override
    public Fighter createMage() {
        return new Fighter("Ice Mage", Faction.ICE, FighterRole.MAGE, createMageWeapon());
    }
}
