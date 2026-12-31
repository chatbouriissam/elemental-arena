package arena.model;

/**
 * Pure Java visual and text theme data for a faction (no Swing/AWT types).
 * Supplied by {@code FactionFactory} so the UI looks up colors and labels instead
 * of branching on faction constants.
 */
public record FactionTheme(
        String key,
        String startButtonLabel,
        String strikeDescription,
        Rgb primary,
        Rgb dark,
        Rgb trim,
        Rgb glow,
        Rgb hpBar,
        Rgb accent,
        Rgb cardBorder,
        Rgb buttonBg,
        Rgb buttonBorder,
        Rgb skyTop,
        Rgb horizon,
        Rgb mountain,
        Rgb ground,
        Rgb ambientParticle,
        boolean risingParticles
) {
    /**
     * Framework-independent RGB color triple (0–255 per channel).
     */
    public record Rgb(int r, int g, int b) {
    }
}
