package arena.ui;

import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Provides one consistent cached font ("Caveat Brush", bundled under OFL) for all text
 * drawn inside the game window so Windows and Linux look identical.
 * Falls back to {@code SansSerif} only if the bundled font resource cannot be loaded.
 */
public final class UiFonts {
    private static final String BUNDLED_FONT_RESOURCE = "/fonts/CaveatBrush-Regular.ttf";

    private static final Font BASE_FONT;
    private static final String FAMILY_NAME;
    private static final boolean SINGLE_WEIGHT;

    private static final Map<Integer, Font> FONT_CACHE = new HashMap<>();

    static {
        Font loaded = null;
        String chosenName = "SansSerif";
        boolean singleWeight = false;

        try (InputStream is = UiFonts.class.getResourceAsStream(BUNDLED_FONT_RESOURCE)) {
            if (is != null) {
                Font base = Font.createFont(Font.TRUETYPE_FONT, is);
                try {
                    GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(base);
                } catch (Exception ignored) {
                    // Registration can fail in restricted environments; derived font still works.
                }
                loaded = base;
                chosenName = base.getFamily();
                singleWeight = true; // Caveat Brush is single-weight; avoid faux-bold blurring.
            }
        } catch (Exception ignored) {
            // Fall back to SansSerif below.
        }

        if (loaded == null) {
            loaded = new Font("SansSerif", Font.BOLD, 16);
            chosenName = "SansSerif";
            singleWeight = false;
        }

        BASE_FONT = loaded;
        FAMILY_NAME = chosenName;
        SINGLE_WEIGHT = singleWeight;
    }

    private UiFonts() {
    }

    public static String getDisplayFamilyName() {
        return FAMILY_NAME;
    }

    public static synchronized Font display(float size) {
        int key = Math.max(12, Math.round(size));
        return FONT_CACHE.computeIfAbsent(key, s ->
                SINGLE_WEIGHT ? BASE_FONT.deriveFont(Font.PLAIN, (float) s)
                        : BASE_FONT.deriveFont(Font.BOLD, (float) s));
    }

    /**
     * Kept as an alias to {@link #display(float)} so every UI label, number,
     * description, card, and banner renders in the same bundled Caveat Brush font.
     */
    public static Font readable(int style, float size) {
        return display(size);
    }
}
