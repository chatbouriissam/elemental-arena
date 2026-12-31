package arena.factory;

import arena.composite.Fighter;
import arena.composite.Hero;
import arena.model.ElementalEffect;
import arena.model.Faction;
import arena.model.FactionTheme;
import arena.model.FactionTheme.Rgb;
import arena.model.FighterRole;
import arena.model.Weapon;

/**
 * Concrete factory of the Abstract Factory pattern for the Fire faction.
 */
public class FireFactory implements FactionFactory {
    private static final ElementalEffect BURN_EFFECT = Hero::applyBurn;

    private static final FactionTheme THEME = new FactionTheme(
            "fire",
            "Play as Fire",
            "Full hit + burn",
            new Rgb(220, 74, 38),   // primary
            new Rgb(96, 26, 22),    // dark
            new Rgb(255, 194, 78),  // trim
            new Rgb(255, 142, 48),  // glow
            new Rgb(238, 92, 48),   // hpBar
            new Rgb(255, 132, 54),  // accent
            new Rgb(224, 102, 56),  // cardBorder
            new Rgb(216, 76, 36),   // buttonBg
            new Rgb(255, 204, 112), // buttonBorder
            new Rgb(68, 22, 22),    // skyTop
            new Rgb(196, 78, 34),   // horizon
            new Rgb(56, 20, 22),    // mountain
            new Rgb(62, 32, 28),    // ground
            new Rgb(255, 168, 68),  // ambientParticle
            true                    // risingParticles (embers)
    );

    @Override
    public Faction getFaction() {
        return Faction.FIRE;
    }

    @Override
    public ElementalEffect createElementalEffect() {
        return BURN_EFFECT;
    }

    @Override
    public FactionTheme getTheme() {
        return THEME;
    }

    @Override
    public Weapon createWarriorWeapon() {
        return new Weapon("Flame Sword", Faction.FIRE, FighterRole.WARRIOR.getBaseAttack(), createElementalEffect());
    }

    @Override
    public Weapon createMageWeapon() {
        return new Weapon("Pyre Staff", Faction.FIRE, FighterRole.MAGE.getBaseAttack(), createElementalEffect());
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
