package arena.factory;

import arena.model.Faction;
import arena.model.FactionTheme;

import java.util.EnumMap;
import java.util.Map;

/**
 * Central registry mapping each {@link Faction} to its {@link FactionFactory}.
 * Fails loudly for null or unregistered factions instead of silently falling back.
 */
public final class FactionRegistry {
    private static final Map<Faction, FactionFactory> FACTORIES = new EnumMap<>(Faction.class);

    static {
        register(new FireFactory());
        register(new IceFactory());
    }

    private FactionRegistry() {
    }

    public static void register(FactionFactory factory) {
        if (factory == null || factory.getFaction() == null) {
            throw new IllegalArgumentException("Factory and its faction cannot be null.");
        }
        FACTORIES.put(factory.getFaction(), factory);
    }

    public static FactionFactory getFactory(Faction faction) {
        if (faction == null) {
            throw new IllegalArgumentException("Faction cannot be null.");
        }
        FactionFactory factory = FACTORIES.get(faction);
        if (factory == null) {
            throw new IllegalArgumentException("No factory registered for faction: " + faction);
        }
        return factory;
    }

    public static FactionTheme getTheme(Faction faction) {
        return getFactory(faction).getTheme();
    }
}
