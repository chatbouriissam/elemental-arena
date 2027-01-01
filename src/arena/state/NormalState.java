package arena.state;

import arena.composite.Hero;

/**
 * Default healthy state: the fighter can act normally and has no ongoing effect.
 */
public class NormalState implements FighterState {

    @Override
    public String getName() {
        return "Normal";
    }

    @Override
    public boolean canAct() {
        return true;
    }

    @Override
    public String onTurnStart(Hero self) {
        return "";
    }

    @Override
    public String onTurnEnd(Hero self) {
        if (self.isFreezeImmune()) {
            self.setFreezeImmune(false);
        }
        return "";
    }

    @Override
    public String applyBurn(Hero self) {
        self.setState(new BurningState());
        return self.getName() + " is now Burning (" + BurningState.BURN_DAMAGE
                + " damage at start of next " + BurningState.INITIAL_TURNS + " turns).";
    }

    @Override
    public String applyFreeze(Hero self) {
        if (self.isFreezeImmune()) {
            return self.getName() + " resists freezing right after thawing!";
        }
        self.setState(new FrozenState());
        return self.getName() + " is now Frozen (cannot act on its team's next turn).";
    }

    @Override
    public String toString() {
        return getName();
    }
}
