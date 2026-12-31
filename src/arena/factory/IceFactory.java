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
 * Concrete factory of the Abstract Factory pattern for the Ice faction.
 */
public class IceFactory implements FactionFactory {
    private static final ElementalEffect FREEZE_EFFECT = new ElementalEffect() {
        @Override
        public String apply(Hero target) {
            return target.applyFreeze();
        }

        @Override
        public boolean isUsefulOn(Hero target) {
            return target.isAlive() && target.canAct() && !target.isFreezeImmune();
        }
    };

    private static final FactionTheme THEME = new FactionTheme(
            "ice",
            "Play as Ice",
            "Full hit + freeze",
            new Rgb(56, 148, 224),  // primary
            new Rgb(24, 54, 96),    // dark
            new Rgb(172, 232, 255), // trim
            new Rgb(110, 220, 255), // glow
            new Rgb(64, 178, 238),  // hpBar
            new Rgb(96, 210, 255),  // accent
            new Rgb(76, 178, 238),  // cardBorder
            new Rgb(46, 146, 224),  // buttonBg
            new Rgb(172, 236, 255), // buttonBorder
            new Rgb(16, 38, 68),    // skyTop
            new Rgb(46, 134, 186),  // horizon
            new Rgb(22, 54, 88),    // mountain
            new Rgb(46, 76, 108),   // ground
            new Rgb(220, 246, 255), // ambientParticle
            false                   // risingParticles (snowflakes fall)
    );

    @Override
    public Faction getFaction() {
        return Faction.ICE;
    }

    @Override
    public ElementalEffect createElementalEffect() {
        return FREEZE_EFFECT;
    }

    @Override
    public FactionTheme getTheme() {
        return THEME;
    }

    @Override
    public Weapon createWarriorWeapon() {
        return new Weapon("Frost Axe", Faction.ICE, FighterRole.WARRIOR.getBaseAttack(), createElementalEffect());
    }

    @Override
    public Weapon createMageWeapon() {
        return new Weapon("Glacier Wand", Faction.ICE, FighterRole.MAGE.getBaseAttack(), createElementalEffect());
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
