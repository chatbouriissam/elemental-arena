package arena.factory;

import arena.composite.Fighter;
import arena.model.ElementalEffect;
import arena.model.Faction;
import arena.model.FactionTheme;
import arena.model.Weapon;

/**
 * Abstract Factory interface for creating a matching faction family:
 * fighters, weapons, elemental effect, and pure Java theme data.
 */
public interface FactionFactory {
    Faction getFaction();

    ElementalEffect createElementalEffect();

    FactionTheme getTheme();

    Weapon createWarriorWeapon();

    Weapon createMageWeapon();

    Fighter createWarrior();

    Fighter createMage();
}
