package arena.strategy;

import arena.composite.Hero;
import arena.composite.Team;
import arena.decorator.ShieldDecorator;
import arena.game.BattleEngine;
import arena.model.ActionType;
import arena.model.GameAction;

import java.util.List;
import java.util.Random;

/**
 * "Hard" AI strategy that plays purposefully:
 * <ol>
 *   <li>Takes immediate knockouts (prioritizing the highest-attack target).</li>
 *   <li>Uses Storm when it hits two living enemies (especially for lethal or high total damage).</li>
 *   <li>Avoids wasting elemental effects (such as Freeze on already-frozen or immune targets).</li>
 *   <li>Equips Sharp Weapon and Shield sensibly when healthy enough to get full value.</li>
 * </ol>
 */
public class TacticalStrategy implements AIStrategy {
    private final Random random;

    public TacticalStrategy() {
        this(new Random());
    }

    public TacticalStrategy(Random random) {
        if (random == null) {
            throw new IllegalArgumentException("Random cannot be null.");
        }
        this.random = random;
    }

    @Override
    public String getName() {
        return "Hard";
    }

    @Override
    public GameAction chooseAction(BattleEngine engine) {
        List<GameAction> legalActions = engine.getLegalActions();
        if (legalActions.isEmpty()) {
            throw new IllegalStateException("No legal actions available for the computer.");
        }

        Team active = engine.getActiveTeam();
        Team enemy = engine.getEnemyTeam();
        int livingEnemies = enemy.getLivingCount();

        // 0. If Storm defeats every remaining enemy, take the instant win immediately.
        if (livingEnemies >= 2) {
            for (GameAction action : legalActions) {
                if (action.type() == ActionType.TEAM_ATTACK) {
                    Hero actor = active.getMember(action.actorIndex());
                    int halfAtk = actor.getAttack() / 2;
                    boolean wipesTeam = true;
                    for (Hero target : enemy.getMembers()) {
                        if (target.isAlive() && estimateDamage(halfAtk, target) < target.getHp()) {
                            wipesTeam = false;
                            break;
                        }
                    }
                    if (wipesTeam) {
                        return action;
                    }
                }
            }
        }

        // 1. Always secure an immediate single-attack knockout; prefer highest-attack threat.
        GameAction bestKo = null;
        int bestKoThreat = -1;
        for (GameAction action : legalActions) {
            if (action.type() == ActionType.SINGLE_ATTACK) {
                Hero actor = active.getMember(action.actorIndex());
                Hero target = enemy.getMember(action.targetIndex());
                int dmg = estimateDamage(actor.getAttack(), target);
                if (dmg >= target.getHp()) {
                    int threat = target.getAttack();
                    if (threat > bestKoThreat) {
                        bestKoThreat = threat;
                        bestKo = action;
                    }
                }
            }
        }
        if (bestKo != null) {
            return bestKo;
        }

        // 2. Score all remaining legal actions.
        GameAction bestAction = legalActions.get(0);
        double bestScore = Double.NEGATIVE_INFINITY;

        for (GameAction action : legalActions) {
            double score = scoreAction(action, active, enemy, livingEnemies) + random.nextDouble() * 0.25;
            if (score > bestScore) {
                bestScore = score;
                bestAction = action;
            }
        }
        return bestAction;
    }

    private double scoreAction(GameAction action, Team active, Team enemy, int livingEnemies) {
        Hero actor = active.getMember(action.actorIndex());
        return switch (action.type()) {
            case SINGLE_ATTACK -> scoreSingleAttack(actor, enemy.getMember(action.targetIndex()));
            case TEAM_ATTACK -> scoreTeamAttack(actor, enemy, livingEnemies);
            case SHARP_WEAPON -> scoreSharpWeapon(actor, livingEnemies);
            case SHIELD -> scoreShield(actor, livingEnemies);
        };
    }

    private double scoreSingleAttack(Hero actor, Hero target) {
        int dmg = estimateDamage(actor.getAttack(), target);
        double score = dmg;
        // Bonus for focusing the squishier / higher-attack threat.
        score += target.getAttack() * 0.15;
        // Reward useful elemental effects; penalize wasting Freeze on frozen/immune enemies.
        if (actor.getWeapon().getElementalEffect().isUsefulOn(target)) {
            score += 12.0;
        } else {
            score -= 14.0;
        }
        // Slightly prefer keeping damage pressure on already injured enemies.
        if (target.getHp() <= target.getMaxHp() / 2) {
            score += 5.0;
        }
        return score;
    }

    private double scoreTeamAttack(Hero actor, Team enemy, int livingEnemies) {
        int halfAtk = actor.getAttack() / 2;
        int totalDamage = 0;
        int kills = 0;
        for (Hero target : enemy.getMembers()) {
            if (target.isAlive()) {
                int dmg = estimateDamage(halfAtk, target);
                totalDamage += Math.min(target.getHp(), dmg);
                if (dmg >= target.getHp()) {
                    kills++;
                }
            }
        }
        if (livingEnemies >= 2) {
            // Strongly favor Storm when hitting both enemies (especially if it scores a KO).
            return totalDamage + 20.0 + kills * 50.0;
        }
        // Against one enemy, Storm deals half damage with no status effect — usually inferior.
        return totalDamage + kills * 40.0 - 20.0;
    }

    private double scoreSharpWeapon(Hero actor, int livingEnemies) {
        double hpRatio = (double) actor.getHp() / actor.getMaxHp();
        if (hpRatio < 0.45) {
            return 8.0; // Low HP: attacking is safer than spending a turn buffing.
        }
        return 30.0 + actor.getAttack() * 0.25 + (livingEnemies >= 2 ? 12.0 : 0.0);
    }

    private double scoreShield(Hero actor, int livingEnemies) {
        double hpRatio = (double) actor.getHp() / actor.getMaxHp();
        if (hpRatio < 0.35 || livingEnemies < 2) {
            return 6.0; // Too late for Shield, or only one enemy remains.
        }
        return 26.0 + hpRatio * 14.0;
    }

    private int estimateDamage(int rawDamage, Hero target) {
        int reduction = target.hasShield() ? ShieldDecorator.DAMAGE_REDUCTION : 0;
        return Math.max(0, rawDamage - reduction);
    }
}
