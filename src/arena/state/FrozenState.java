package arena.state;

import arena.composite.Hero;

/**
 * Frozen state: the fighter cannot act during its team's next turn.
 * When that turn ends, it thaws back to {@link NormalState} with temporary freeze immunity.
 */
public class FrozenState implements FighterState {

    @Override
    public String getName() {
        return "Frozen";
    }

    @Override
    public boolean canAct() {
        return false;
    }

    @Override
    public String onTurnStart(Hero self) {
        return self.getName() + " is Frozen and cannot act this turn.";
    }

    @Override
    public String onTurnEnd(Hero self) {
        self.setState(new NormalState());
        self.setFreezeImmune(true);
        return self.getName() + " thaws out (immune to freezing on the next enemy turn).";
    }

    @Override
    public String applyBurn(Hero self) {
        self.setState(new BurningState());
        return self.getName() + " thaws from the fire and is now Burning!";
    }

    @Override
    public String applyFreeze(Hero self) {
        return self.getName() + " is already Frozen.";
    }

    @Override
    public String toString() {
        return getName();
    }
}
