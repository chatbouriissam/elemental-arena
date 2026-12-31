package arena.strategy;

import arena.game.BattleEngine;
import arena.model.GameAction;

/**
 * Strategy interface of the Strategy pattern.
 * Defines a swappable decision algorithm for the computer opponent.
 */
public interface AIStrategy {
    /**
     * Human-readable difficulty label (e.g., "Easy" or "Hard").
     */
    String getName();

    /**
     * Selects one legal action for the active team in {@code engine}.
     */
    GameAction chooseAction(BattleEngine engine);
}
