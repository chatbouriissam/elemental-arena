package arena.strategy;

import arena.composite.Team;
import arena.model.GameAction;

import java.util.List;

/**
 * Read-only view of the current battle state exposed to AI strategies.
 * Breaks the circular package dependency between {@code arena.game} and {@code arena.strategy}.
 */
public interface BattleView {
    Team getActiveTeam();

    Team getEnemyTeam();

    List<GameAction> getLegalActions();
}
