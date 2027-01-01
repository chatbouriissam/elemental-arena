package arena.composite;

import arena.model.Faction;

import java.util.List;

/**
 * Component interface of the Composite pattern.
 * Kept strictly to operations that make sense for BOTH an individual {@link Hero}
 * (leaf/decorator) and a {@link Team} (composite).
 */
public interface Combatant {
    String getName();

    Faction getFaction();

    int getHp();

    int getMaxHp();

    boolean isAlive();

    boolean canAct();

    /**
     * Inflicts damage on this combatant.
     *
     * @param amount raw incoming damage
     * @return actual damage taken after reductions and HP clamping
     */
    int takeDamage(int amount);

    /**
     * Triggered at the start of this combatant's team's turn.
     *
     * @return battle log messages produced by turn-start effects
     */
    List<String> onTurnStart();

    /**
     * Triggered at the end of this combatant's team's turn.
     *
     * @return battle log messages produced by turn-end effects
     */
    List<String> onTurnEnd();
}
