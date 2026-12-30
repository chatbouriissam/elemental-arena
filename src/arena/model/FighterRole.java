package arena.model;

/**
 * The two fighter roles available on each team, with their base stats.
 */
public enum FighterRole {
    WARRIOR("Warrior", 80, 30),
    MAGE("Mage", 60, 38);

    private final String displayName;
    private final int maxHp;
    private final int baseAttack;

    FighterRole(String displayName, int maxHp, int baseAttack) {
        this.displayName = displayName;
        this.maxHp = maxHp;
        this.baseAttack = baseAttack;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getMaxHp() {
        return maxHp;
    }

    public int getBaseAttack() {
        return baseAttack;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
