package arena.state;

import arena.composite.Combatant;

/**
 * Burning state: deals 6 damage at the start of the fighter's team's next 2 turns.
 * Damage goes through {@code self.takeDamage(int)} so any Shield decorator applies.
 */
public class BurningState implements FighterState {
    public static final int BURN_DAMAGE = 6;
    public static final int INITIAL_TURNS = 2;

    private int remainingTurns;

    public BurningState() {
        this.remainingTurns = INITIAL_TURNS;
    }

    public int getRemainingTurns() {
        return remainingTurns;
    }

    @Override
    public String getName() {
        return "Burning";
    }

    @Override
    public boolean canAct() {
        return true;
    }

    @Override
    public String onTurnStart(Combatant self) {
        int actualDamage = self.takeDamage(BURN_DAMAGE);
        remainingTurns--;

        String message = self.getName() + " takes " + actualDamage + " burn damage";
        if (!self.isAlive()) {
            return message + " and is defeated!";
        }
        if (remainingTurns <= 0) {
            self.setState(new NormalState());
            return message + ". The burn fades.";
        }
        return message + " (" + remainingTurns + " burn turn left).";
    }

    @Override
    public String onTurnEnd(Combatant self) {
        if (self.isFreezeImmune()) {
            self.setFreezeImmune(false);
        }
        return "";
    }

    @Override
    public String applyBurn(Combatant self) {
        self.setState(new BurningState());
        return self.getName() + "'s burn is refreshed (2 turns).";
    }

    @Override
    public String applyFreeze(Combatant self) {
        if (self.isFreezeImmune()) {
            return self.getName() + " resists freezing right after thawing!";
        }
        self.setState(new FrozenState());
        return self.getName() + "'s burn is replaced by Frozen!";
    }

    @Override
    public String toString() {
        return getName() + " (" + remainingTurns + ")";
    }
}
