package arena.model;

/**
 * The two opposing factions in Elemental Arena.
 * Creation of fighters, weapons, elemental effects, and theme data is handled
 * by {@code arena.factory.FactionFactory} implementations.
 */
public enum Faction {
    FIRE("Fire"),
    ICE("Ice");

    private final String displayName;

    Faction(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Faction opposite() {
        return this == FIRE ? ICE : FIRE;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
