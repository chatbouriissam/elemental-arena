package arena.state;

import arena.composite.Hero;

/**
 * State interface of the State pattern.
 * Each state encapsulates how a fighter behaves at turn start, at turn end,
 * and when hit by a Fire or Ice single attack.
 *
 * <p>No other class uses if/else or switch on the fighter's state type.</p>
 */
public interface FighterState {
    String getName();

    boolean canAct();

    /**
     * Triggered at the start of the fighter's team's turn.
     *
     * @param self outermost Combatant reference (preserving any decorators)
     * @return a battle log message, or an empty string if nothing happened
     */
    String onTurnStart(Hero self);

    /**
     * Triggered at the end of the fighter's team's turn.
     *
     * @param self outermost Hero reference (preserving any decorators)
     * @return a battle log message, or an empty string if nothing happened
     */
    String onTurnEnd(Hero self);

    /**
     * Triggered when hit by a single Fire attack.
     */
    String applyBurn(Hero self);

    /**
     * Triggered when hit by a single Ice attack.
     */
    String applyFreeze(Hero self);
}
