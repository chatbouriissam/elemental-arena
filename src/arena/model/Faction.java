package arena.model;

import arena.composite.Combatant;

/**
 * The two opposing factions in Elemental Arena.
 * Each faction defines its own elemental effect on a single attack.
 */
public enum Faction {
    FIRE("Fire") {
        @Override
        public String applyElementalEffect(Combatant target) {
            return target.applyBurn();
        }
    },
    ICE("Ice") {
        @Override
        public String applyElementalEffect(Combatant target) {
            return target.applyFreeze();
        }
    };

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

    /**
     * Applies this faction's elemental status effect to a target hit by a single attack.
     *
     * @param target the attacked combatant
     * @return a human-readable battle log message describing the effect
     */
    public abstract String applyElementalEffect(Combatant target);

    @Override
    public String toString() {
        return displayName;
    }
}
