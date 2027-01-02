package arena.strategy;

import arena.composite.Hero;
import arena.composite.Team;
import arena.decorator.ShieldDecorator;
import arena.model.ActionType;
import arena.model.GameAction;

import java.util.List;
import java.util.Random;

/**
 * "Easy" AI strategy matching the original computer behavior:
 * takes an immediate single-attack knockout if available, otherwise picks
 * randomly among all legal actions.
 */
public class RandomStrategy implements AIStrategy {
    private final Random random;

    public RandomStrategy() {
        this(new Random());
    }

    public RandomStrategy(Random random) {
        if (random == null) {
            throw new IllegalArgumentException("Random cannot be null.");
        }
        this.random = random;
    }

    @Override
    public String getName() {
        return "Easy";
    }

    @Override
    public GameAction chooseAction(BattleView view) {
        List<GameAction> legalActions = view.getLegalActions();
        if (legalActions.isEmpty()) {
            throw new IllegalStateException("No legal actions available for the computer.");
        }

        Team active = view.getActiveTeam();
        Team enemy = view.getEnemyTeam();

        for (GameAction action : legalActions) {
            if (action.type() == ActionType.SINGLE_ATTACK) {
                Hero actor = active.getMember(action.actorIndex());
                Hero target = enemy.getMember(action.targetIndex());
                int estimatedDamage = Math.max(0, actor.getAttack() - (target.hasShield() ? ShieldDecorator.DAMAGE_REDUCTION : 0));
                if (estimatedDamage >= target.getHp()) {
                    return action;
                }
            }
        }

        return legalActions.get(random.nextInt(legalActions.size()));
    }
}
