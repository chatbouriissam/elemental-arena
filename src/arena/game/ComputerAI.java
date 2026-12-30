package arena.game;

import arena.composite.Combatant;
import arena.composite.Team;
import arena.model.ActionType;
import arena.model.GameAction;

import java.util.List;
import java.util.Random;

/**
 * Computer opponent strategy.
 * Takes a winning single-attack knockout if one is immediately available;
 * otherwise picks randomly among all legal actions so matches stay varied.
 */
public class ComputerAI {
    private final Random random;

    public ComputerAI() {
        this(new Random());
    }

    public ComputerAI(Random random) {
        this.random = random;
    }

    public GameAction chooseAction(BattleEngine engine) {
        List<GameAction> legalActions = engine.getLegalActions();
        if (legalActions.isEmpty()) {
            throw new IllegalStateException("No legal actions available for the computer.");
        }

        Team active = engine.getActiveTeam();
        Team enemy = engine.getEnemyTeam();

        // Look for an immediate knockout using a single attack.
        for (GameAction action : legalActions) {
            if (action.type() == ActionType.SINGLE_ATTACK) {
                Combatant actor = active.getMember(action.actorIndex());
                Combatant target = enemy.getMember(action.targetIndex());
                int estimatedDamage = actor.getAttack() - (target.hasShield() ? 8 : 0);
                if (estimatedDamage >= target.getHp()) {
                    return action;
                }
            }
        }

        return legalActions.get(random.nextInt(legalActions.size()));
    }
}
