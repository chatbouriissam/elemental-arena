package arena.factory;

import arena.composite.Fighter;
import arena.model.Faction;
import arena.model.Weapon;

/**
 * Abstract Factory interface for creating a matching family of fighters and weapons.
 * Guarantees that a team's Warrior, Mage, and weapons always belong to the same faction.
 */
public interface FactionFactory {
    Faction getFaction();

    Weapon createWarriorWeapon();

    Weapon createMageWeapon();

    Fighter createWarrior();

    Fighter createMage();
}
