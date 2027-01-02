package arena.game;

import arena.model.GameAction;

import java.util.Collections;
import java.util.List;

/**
 * Structured outcome returned by {@link BattleEngine#executeAction(GameAction)}.
 * Keeps direct attack damage strictly separated from start-of-turn status ticks
 * (such as burn damage) and turn-skip events so frontends never have to diff HP
 * across turn boundaries or parse battle log strings.
 */
public record ActionResult(
        GameAction action,
        String actorName,
        boolean actorIsPlayer,
        boolean[] targetsHit,
        int[] directDamage,
        int totalDirectDamage,
        boolean[] defeatedByAttack,
        String targetStateAfterHit,
        boolean statusChanged,
        List<TurnStartDamage> turnStartDamages,
        boolean turnSkipped
) {
    /**
     * Damage inflicted on one hero at the start of a team's turn (e.g., burn tick).
     */
    public record TurnStartDamage(
            boolean isPlayerSide,
            int heroIndex,
            String heroName,
            String stateName,
            int damage
    ) {
    }

    public ActionResult {
        targetsHit = targetsHit == null ? new boolean[0] : targetsHit.clone();
        directDamage = directDamage == null ? new int[0] : directDamage.clone();
        defeatedByAttack = defeatedByAttack == null ? new boolean[0] : defeatedByAttack.clone();
        targetStateAfterHit = targetStateAfterHit == null ? "" : targetStateAfterHit;
        turnStartDamages = turnStartDamages == null
                ? Collections.emptyList()
                : List.copyOf(turnStartDamages);
    }

    public boolean wasTargetHit(int targetIndex) {
        return targetIndex >= 0 && targetIndex < targetsHit.length && targetsHit[targetIndex];
    }

    public int directDamageFor(int targetIndex) {
        return (targetIndex >= 0 && targetIndex < directDamage.length) ? directDamage[targetIndex] : 0;
    }

    public boolean wasDefeatedByAttack(int targetIndex) {
        return targetIndex >= 0 && targetIndex < defeatedByAttack.length && defeatedByAttack[targetIndex];
    }
}
