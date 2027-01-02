package arena.ui;

import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Provides cached fonts for the UI.
 * Prefers system-installed "Matisse ITC" for display text (titles, buttons, banners);
 * otherwise loads the bundled OFL "Caveat Brush" font from the classpath
 * ({@code /fonts/CaveatBrush-Regular.ttf}), falling back to SansSerif if unavailable.
 * Numbers and small descriptive text always use a crisp readable SansSerif font.
 */
public final class UiFonts {
    private static final String PREFERRED_DISPLAY = "Matisse ITC";
    private static final String BUNDLED_DISPLAY_RESOURCE = "/fonts/CaveatBrush-Regular.ttf";

    private static final Font DISPLAY_BASE;
    private static final String DISPLAY_FAMILY_NAME;
    private static final boolean DISPLAY_USES_BOLD;

    private static final Map<Integer, Font> DISPLAY_CACHE = new HashMap<>();
    private static final Map<Long, Font> READABLE_CACHE = new HashMap<>();

    static {
        Font loaded = null;
        String chosenName = "SansSerif";
        boolean useBold = true;

        try {
            String[] families = GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .getAvailableFontFamilyNames();
            for (String family : families) {
                if (PREFERRED_DISPLAY.equalsIgnoreCase(family)) {
                    loaded = new Font(family, Font.BOLD, 16);
                    chosenName = family;
                    useBold = true;
                    break;
                }
            }
        } catch (Exception ignored) {
            // Fall through to bundled font.
        }

        if (loaded == null) {
            try (InputStream is = UiFonts.class.getResourceAsStream(BUNDLED_DISPLAY_RESOURCE)) {
                if (is != null) {
                    Font base = Font.createFont(Font.TRUETYPE_FONT, is);
                    try {
                        GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(base);
                    } catch (Exception ignored) {
                        // Registration can fail in restricted environments; derived font still works.
                    }
                    loaded = base;
                    chosenName = base.getFamily();
                    useBold = false; // Caveat Brush is single-weight; avoid faux-bold blurring.
                }
            } catch (Exception ignored) {
                // Fall back to SansSerif below.
            }
        }

        if (loaded == null) {
            loaded = new Font("SansSerif", Font.BOLD, 16);
            chosenName = "SansSerif";
            useBold = true;
        }

        DISPLAY_BASE = loaded;
        DISPLAY_FAMILY_NAME = chosenName;
        DISPLAY_USES_BOLD = useBold;
    }

    private UiFonts() {
    }

    public static String getDisplayFamilyName() {
        return DISPLAY_FAMILY_NAME;
    }

    public static synchronized Font display(float size) {
        int key = Math.max(10, Math.round(size));
        return DISPLAY_CACHE.computeIfAbsent(key, s ->
                DISPLAY_USES_BOLD ? DISPLAY_BASE.deriveFont(Font.BOLD, (float) s)
                        : DISPLAY_BASE.deriveFont(Font.PLAIN, (float) s));
    }

    public static synchronized Font readable(int style, float size) {
        int roundedSize = Math.max(9, Math.round(size));
        long key = (((long) style) << 32) | (roundedSize & 0xffffffffL);
        return READABLE_CACHE.computeIfAbsent(key, k -> new Font("SansSerif", style, roundedSize));
    }
}
