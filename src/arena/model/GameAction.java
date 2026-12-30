package arena.model;

/**
 * Immutable description of a single turn decision made by a player or the computer.
 *
 * @param actorIndex  index of the acting fighter in the current team
 * @param type        the action to perform
 * @param targetIndex index of the target fighter in the opposing team (ignored when not a single attack)
 */
public record GameAction(int actorIndex, ActionType type, int targetIndex) {

    public static GameAction singleAttack(int actorIndex, int targetIndex) {
        return new GameAction(actorIndex, ActionType.SINGLE_ATTACK, targetIndex);
    }

    public static GameAction teamAttack(int actorIndex) {
        return new GameAction(actorIndex, ActionType.TEAM_ATTACK, -1);
    }

    public static GameAction sharpWeapon(int actorIndex) {
        return new GameAction(actorIndex, ActionType.SHARP_WEAPON, -1);
    }

    public static GameAction shield(int actorIndex) {
        return new GameAction(actorIndex, ActionType.SHIELD, -1);
    }
}
