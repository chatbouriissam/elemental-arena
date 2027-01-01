package arena.ui;

import arena.factory.FactionRegistry;
import arena.model.Faction;
import arena.model.FactionTheme;
import arena.model.FactionTheme.Rgb;

import java.awt.Color;

/**
 * UI-layer bridge converting pure Java {@link FactionTheme} RGB values into Swing/AWT colors.
 * Keeps all {@code java.awt} dependencies strictly inside {@code arena.ui}.
 */
public final class ThemeColors {
    private ThemeColors() {
    }

    public static FactionTheme themeOf(Faction faction) {
        return FactionRegistry.getTheme(faction);
    }

    public static Color toColor(Rgb rgb) {
        return new Color(rgb.r(), rgb.g(), rgb.b());
    }

    public static Color toColor(Rgb rgb, int alpha) {
        int clamped = Math.max(0, Math.min(255, alpha));
        return new Color(rgb.r(), rgb.g(), rgb.b(), clamped);
    }
}
