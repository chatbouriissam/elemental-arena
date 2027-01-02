package arena.game;

import arena.model.GameAction;
import arena.strategy.AIStrategy;
import arena.strategy.BattleView;
import arena.strategy.RandomStrategy;

import java.util.Random;

/**
 * Context wrapper for the computer opponent that delegates turn decisions to a
 * swappable {@link AIStrategy}.
 */
public class ComputerAI {
    private AIStrategy strategy;

    public ComputerAI() {
        this(new RandomStrategy());
    }

    public ComputerAI(Random random) {
        this(new RandomStrategy(random));
    }

    public ComputerAI(AIStrategy strategy) {
        if (strategy == null) {
            throw new IllegalArgumentException("AI strategy cannot be null.");
        }
        this.strategy = strategy;
    }

    public AIStrategy getStrategy() {
        return strategy;
    }

    public void setStrategy(AIStrategy strategy) {
        if (strategy == null) {
            throw new IllegalArgumentException("AI strategy cannot be null.");
        }
        this.strategy = strategy;
    }

    public GameAction chooseAction(BattleView view) {
        return strategy.chooseAction(view);
    }
}
