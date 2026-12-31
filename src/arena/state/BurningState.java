package arena.state;

import arena.composite.Hero;

/**
 * Burning state: deals {@value #BURN_DAMAGE} damage at the start of the fighter's team's
 * next {@value #INITIAL_TURNS} turns. Damage goes through {@code self.takeDamage(int)} so
 * any Shield decorator reduces it (14 - 8 = 6) rather than bypassing the decorator chain.
 */
public class BurningState implements FighterState {
    public static final int BURN_DAMAGE = 14;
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
    public String onTurnStart(Hero self) {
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
    public String onTurnEnd(Hero self) {
        if (self.isFreezeImmune()) {
            self.setFreezeImmune(false);
        }
        return "";
    }

    @Override
    public String applyBurn(Hero self) {
        self.setState(new BurningState());
        return self.getName() + "'s burn is refreshed (2 turns).";
    }

    @Override
    public String applyFreeze(Hero self) {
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
