package arena.model;

/**
 * The four actions a fighter can perform during a team's turn.
 */
public enum ActionType {
    SINGLE_ATTACK("Single Attack"),
    TEAM_ATTACK("Team Attack"),
    SHARP_WEAPON("Sharp Weapon (+8 ATK)"),
    SHIELD("Shield (-8 DMG)");

    private final String displayName;

    ActionType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
