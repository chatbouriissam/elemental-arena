package arena.model;

import arena.composite.Hero;

/**
 * Pure Java elemental status effect applied by a faction's weapon on a single attack.
 * Created by each concrete {@code FactionFactory} so faction behavior lives in the factory family.
 */
@FunctionalInterface
public interface ElementalEffect {
    /**
     * Applies the elemental effect to the target hero.
     *
     * @param target the hero hit by a single attack
     * @return a human-readable battle log message describing the effect
     */
    String apply(Hero target);
}
