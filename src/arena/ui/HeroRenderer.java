package arena.ui;

import arena.composite.Hero;
import arena.model.ActionType;
import arena.model.Faction;
import arena.model.FactionTheme;
import arena.model.FighterRole;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RadialGradientPaint;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Map;

/**
 * Draws the large elemental hero characters, their visual Decorator gear
 * (Sharp Weapon gleam, Shield bubble), State overlays (Burning flames, Frozen crystal),
 * overhead Name + HP bar + Status Icon, and action card icons using pure Java2D.
 */
public final class HeroRenderer {

    @FunctionalInterface
    private interface StatusIconPainter {
        void paint(Graphics2D g, double cx, double cy, double r, double time);
    }

    // Lookup map avoids any if/else or switch on fighter state names or types.
    private static final Map<String, StatusIconPainter> STATUS_PAINTERS = Map.of(
            "Normal", HeroRenderer::drawNormalIcon,
            "Burning", HeroRenderer::drawFlameIcon,
            "Frozen", HeroRenderer::drawSnowflakeIcon,
            "Defeated", HeroRenderer::drawDefeatedIcon
    );

    private static final Map<String, Color> STATUS_BG_COLORS = Map.of(
            "Normal", new Color(46, 138, 96),
            "Burning", new Color(214, 78, 34),
            "Frozen", new Color(56, 152, 224),
            "Defeated", new Color(84, 88, 96)
    );

    @FunctionalInterface
    private interface WeaponPainter {
        void paint(Graphics2D g, double hx, double hy, boolean sharpened, double time);
    }

    @FunctionalInterface
    private interface HelmAccentPainter {
        void paint(Graphics2D g, Color trim, Color glow, double capeWave);
    }

    @FunctionalInterface
    private interface StrikeEmblemPainter {
        void paint(Graphics2D g, double cx, double cy, double r, double time);
    }

    private static final Map<String, WeaponPainter> WARRIOR_WEAPONS = Map.of(
            "fire", HeroRenderer::drawFlameSword,
            "ice", HeroRenderer::drawFrostAxe
    );

    private static final Map<String, WeaponPainter> MAGE_WEAPONS = Map.of(
            "fire", HeroRenderer::drawPyreStaff,
            "ice", HeroRenderer::drawGlacierWand
    );

    private static final Map<String, HelmAccentPainter> HELM_ACCENTS = Map.of(
            "fire", HeroRenderer::drawFirePlume,
            "ice", HeroRenderer::drawIceHorns
    );

    private static final Map<String, StrikeEmblemPainter> STRIKE_EMBLEMS = Map.of(
            "fire", HeroRenderer::drawFlameIcon,
            "ice", HeroRenderer::drawSnowflakeIcon
    );

    // Reusable buffers, gradients, fonts, and strokes to avoid per-frame allocations.
    private static java.awt.image.BufferedImage hitFlashSprite;
    private static final java.util.Map<String, GradientPaint> GRADIENT_CACHE = new java.util.HashMap<>();
    private static final RadialGradientPaint ORB_GLOW_FIRE = new RadialGradientPaint(
            new Point2D.Double(0, 0), 18f, new float[]{0f, 1f},
            new Color[]{new Color(255, 142, 48), new Color(255, 142, 48, 0)});
    private static final RadialGradientPaint ORB_GLOW_ICE = new RadialGradientPaint(
            new Point2D.Double(0, 0), 18f, new float[]{0f, 1f},
            new Color[]{new Color(110, 220, 255), new Color(110, 220, 255, 0)});
    private static final RadialGradientPaint SWORD_GLOW_NORMAL = new RadialGradientPaint(
            new Point2D.Double(0, -58), 26f, new float[]{0f, 1f},
            new Color[]{new Color(255, 148, 70, 110), new Color(255, 110, 30, 0)});
    private static final RadialGradientPaint SWORD_GLOW_SHARP = new RadialGradientPaint(
            new Point2D.Double(0, -58), 46f, new float[]{0f, 1f},
            new Color[]{new Color(255, 240, 70, 190), new Color(255, 110, 30, 0)});
    private static final RadialGradientPaint AXE_GLOW_SHARP = new RadialGradientPaint(
            new Point2D.Double(14, -76), 44f, new float[]{0f, 1f},
            new Color[]{new Color(220, 250, 255, 200), new Color(110, 210, 255, 0)});
    private static final RadialGradientPaint PYRE_GLOW_NORMAL = new RadialGradientPaint(
            new Point2D.Double(0, -108), 24f, new float[]{0f, 1f},
            new Color[]{new Color(255, 240, 140, 230), new Color(255, 92, 24, 0)});
    private static final RadialGradientPaint PYRE_GLOW_SHARP = new RadialGradientPaint(
            new Point2D.Double(0, -108), 36f, new float[]{0f, 1f},
            new Color[]{new Color(255, 240, 140, 230), new Color(255, 92, 24, 0)});
    private static final RadialGradientPaint GLACIER_GLOW_NORMAL = new RadialGradientPaint(
            new Point2D.Double(0, -96), 24f, new float[]{0f, 1f},
            new Color[]{new Color(210, 250, 255, 230), new Color(72, 186, 255, 0)});
    private static final RadialGradientPaint GLACIER_GLOW_SHARP = new RadialGradientPaint(
            new Point2D.Double(0, -96), 36f, new float[]{0f, 1f},
            new Color[]{new Color(210, 250, 255, 230), new Color(72, 186, 255, 0)});
    private static final java.util.Map<Integer, Font> NAME_FONT_CACHE = new java.util.HashMap<>();
    private static final java.util.Map<Integer, Font> HP_FONT_CACHE = new java.util.HashMap<>();
    private static final BasicStroke STROKE_1_5 = new BasicStroke(1.5f);
    private static final BasicStroke STROKE_1_8 = new BasicStroke(1.8f);
    private static final BasicStroke STROKE_2_0 = new BasicStroke(2.0f);
    private static final BasicStroke STROKE_2_5 = new BasicStroke(2.5f);
    private static final BasicStroke STROKE_2_8 = new BasicStroke(2.8f);
    private static final BasicStroke STROKE_3_0 = new BasicStroke(3.0f);
    private static final BasicStroke STROKE_4_5_ROUND = new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final BasicStroke STROKE_2_5_ROUND = new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

    private static java.awt.image.BufferedImage ensureHitFlashBuffer(int w, int h) {
        if (hitFlashSprite == null || hitFlashSprite.getWidth() < w || hitFlashSprite.getHeight() < h) {
            hitFlashSprite = new java.awt.image.BufferedImage(
                    Math.max(1, w), Math.max(1, h), java.awt.image.BufferedImage.TYPE_INT_ARGB);
        }
        return hitFlashSprite;
    }

    private static GradientPaint cachedGrad(String key, float x1, float y1, Color c1, float x2, float y2, Color c2) {
        return GRADIENT_CACHE.computeIfAbsent(key, k -> new GradientPaint(x1, y1, c1, x2, y2, c2));
    }

    private HeroRenderer() {
    }

    /**
     * Draws one hero centered horizontally at {@code cx}, feet resting on {@code footY}.
     *
     * @param facingRight true for left-side player heroes, false for right-side enemies
     */
    public static void drawHero(Graphics2D g, Hero hero, double cx, double footY,
                                double scale, boolean facingRight, double time,
                                boolean hovered, boolean selected, boolean isTarget,
                                float hitFlash, float deathFade) {
        FactionTheme theme = ThemeColors.themeOf(hero.getFaction());
        FighterRole role = hero.getRole();
        boolean alive = hero.isAlive();

        Color primary = ThemeColors.toColor(theme.primary());
        Color dark = ThemeColors.toColor(theme.dark());
        Color trim = ThemeColors.toColor(theme.trim());
        Color glow = ThemeColors.toColor(theme.glow());

        // Ground shadow beneath the hero.
        double shadowW = (alive ? 116 : 138) * scale;
        double shadowH = 24 * scale;
        g.setColor(new Color(0, 0, 0, alive ? 110 : 75));
        g.fill(new Ellipse2D.Double(cx - shadowW / 2, footY - shadowH / 2, shadowW, shadowH));

        // Subtle selection ring or pulsing target reticle beneath the feet.
        if (selected && alive) {
            double pulse = 1.0 + 0.05 * Math.sin(time * 5.0);
            g.setColor(new Color(255, 220, 108, 200));
            g.setStroke(new BasicStroke((float) (4.0 * scale)));
            g.draw(new Ellipse2D.Double(cx - 68 * scale * pulse, footY - 17 * scale * pulse,
                    136 * scale * pulse, 34 * scale * pulse));
        } else if (isTarget && alive) {
            double pulse = 1.0 + 0.08 * Math.sin(time * 7.5);
            g.setColor(new Color(255, 92, 74, 220));
            g.setStroke(new BasicStroke((float) (4.0 * scale), BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND, 10f, new float[]{(float) (10 * scale), (float) (7 * scale)},
                    (float) (time * 30)));
            g.draw(new Ellipse2D.Double(cx - 72 * scale * pulse, footY - 19 * scale * pulse,
                    144 * scale * pulse, 38 * scale * pulse));
        } else if (hovered && alive) {
            g.setColor(new Color(255, 255, 255, 120));
            g.setStroke(new BasicStroke((float) (2.5 * scale)));
            g.draw(new Ellipse2D.Double(cx - 64 * scale, footY - 15 * scale, 128 * scale, 30 * scale));
        }

        // Apply character transform: flip horizontally if facing left.
        double bob = alive ? Math.sin(time * 2.8 + (role == FighterRole.MAGE ? 1.7 : 0.0)) * 4.5 * scale : 0;

        if (hitFlash > 0.01f && alive) {
            // Reuse a transparent sprite buffer so SRC_ATOP flashes ONLY the hero silhouette.
            int padW = (int) Math.ceil(300 * scale);
            int padH = (int) Math.ceil(280 * scale);
            int anchorX = (int) Math.round(padW * 0.5);
            int anchorY = (int) Math.round(padH * 0.88);
            java.awt.image.BufferedImage sprite = ensureHitFlashBuffer(padW, padH);
            Graphics2D sg = sprite.createGraphics();
            sg.setComposite(java.awt.AlphaComposite.Clear);
            sg.fillRect(0, 0, padW, padH);
            sg.setComposite(java.awt.AlphaComposite.SrcOver);
            sg.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            sg.translate(anchorX, anchorY);
            if (!facingRight) {
                sg.scale(-1, 1);
            }
            sg.scale(scale, scale);
            if (role == FighterRole.WARRIOR) {
                drawWarriorBody(sg, primary, dark, trim, glow, theme.key(), hero.hasSharpWeapon(), time);
            } else {
                drawMageBody(sg, primary, dark, trim, glow, theme.key(), hero.hasSharpWeapon(), time);
            }
            if (hero.hasShield()) {
                drawEquippedShield(sg, time);
            }
            sg.setComposite(java.awt.AlphaComposite.getInstance(
                    java.awt.AlphaComposite.SRC_ATOP, Math.min(0.75f, hitFlash)));
            sg.setColor(Color.WHITE);
            sg.fillRect(-140, -250, 290, 270);
            sg.dispose();
            int dx = (int) Math.round(cx - anchorX);
            int dy = (int) Math.round(footY + bob - anchorY);
            g.drawImage(sprite, dx, dy, dx + padW, dy + padH, 0, 0, padW, padH, null);
        } else {
            Graphics2D hg = (Graphics2D) g.create();
            hg.translate(cx, footY + bob);
            if (!facingRight) {
                hg.scale(-1, 1);
            }
            hg.scale(scale, scale);

            if (!alive) {
                hg.setComposite(java.awt.AlphaComposite.getInstance(
                        java.awt.AlphaComposite.SRC_OVER, Math.max(0.28f, deathFade)));
                hg.translate(0, -16);
                hg.rotate(-1.25);
                hg.translate(0, 62);
            }

            if (role == FighterRole.WARRIOR) {
                drawWarriorBody(hg, primary, dark, trim, glow, theme.key(), hero.hasSharpWeapon(), time);
            } else {
                drawMageBody(hg, primary, dark, trim, glow, theme.key(), hero.hasSharpWeapon(), time);
            }

            // Decorator visual: Shield dome in front of the hero.
            if (hero.hasShield() && alive) {
                drawEquippedShield(hg, time);
            }
            hg.dispose();
        }

        // State visual overlays drawn upright above the hero (no branching on state types:
        // uses the same status map or state-name checks only via transparent rendering hooks).
        if (alive) {
            drawStateOverlay(g, hero.getStateName(), cx, footY + bob, scale, time);
        }
    }

    private static void drawWarriorBody(Graphics2D g, Color primary, Color dark,
                                        Color trim, Color glow, String themeKey,
                                        boolean sharpened, double time) {
        double capeWave = Math.sin(time * 3.4) * 8;

        // Flowing cape behind torso.
        GeneralPath cape = new GeneralPath();
        cape.moveTo(-18, -148);
        cape.quadTo(-56 + capeWave * 0.4, -90, -64 + capeWave, -18);
        cape.lineTo(-22 + capeWave * 0.5, -26);
        cape.lineTo(2, -135);
        cape.closePath();
        g.setColor(dark);
        g.fill(cape);
        g.setColor(primary.darker());
        g.setStroke(new BasicStroke(2.5f));
        g.draw(cape);

        // Boots & armored legs.
        g.setColor(new Color(44, 48, 60));
        g.fill(new RoundRectangle2D.Double(-28, -56, 22, 54, 10, 10));
        g.fill(new RoundRectangle2D.Double(6, -56, 22, 54, 10, 10));
        g.setColor(dark);
        g.fill(new RoundRectangle2D.Double(-30, -18, 28, 18, 8, 8));
        g.fill(new RoundRectangle2D.Double(4, -18, 30, 18, 8, 8));
        g.setColor(trim);
        g.setStroke(new BasicStroke(2f));
        g.draw(new RoundRectangle2D.Double(-28, -56, 22, 54, 10, 10));
        g.draw(new RoundRectangle2D.Double(6, -56, 22, 54, 10, 10));

        // Armored torso / breastplate.
        GeneralPath torso = new GeneralPath();
        torso.moveTo(-34, -140);
        torso.lineTo(34, -140);
        torso.lineTo(24, -56);
        torso.lineTo(-24, -56);
        torso.closePath();
        g.setPaint(cachedGrad("w_torso_" + themeKey, -34, -140, primary.brighter(), 34, -56, dark));
        g.fill(torso);
        g.setColor(trim);
        g.setStroke(STROKE_3_0);
        g.draw(torso);

        // Belt emblem.
        g.setColor(trim);
        g.fill(new RoundRectangle2D.Double(-25, -70, 50, 10, 4, 4));
        g.setColor(glow);
        g.fill(new Ellipse2D.Double(-7, -71, 14, 12));

        // Chest crest.
        g.setColor(new Color(255, 255, 255, 65));
        g.fill(new Polygon(new int[]{0, 13, 0, -13}, new int[]{-126, -104, -84, -104}, 4));

        // Broad pauldrons (shoulders).
        g.setPaint(cachedGrad("w_pauldron_" + themeKey, -52, -150, primary.brighter(), -12, -116, dark));
        g.fill(new Ellipse2D.Double(-52, -152, 38, 34));
        g.fill(new Ellipse2D.Double(14, -152, 38, 34));
        g.setColor(trim);
        g.setStroke(STROKE_2_5);
        g.draw(new Ellipse2D.Double(-52, -152, 38, 34));
        g.draw(new Ellipse2D.Double(14, -152, 38, 34));

        // Weapon arm raised slightly forward.
        g.setColor(new Color(52, 56, 70));
        g.fill(new RoundRectangle2D.Double(22, -130, 26, 48, 12, 12));
        g.setColor(trim);
        g.fill(new Ellipse2D.Double(28, -94, 20, 20));

        // Weapon selected via theme key lookup (no faction conditionals).
        WARRIOR_WEAPONS.getOrDefault(themeKey, HeroRenderer::drawFlameSword)
                .paint(g, 38, -86, sharpened, time);

        // Helmet & visor.
        g.setPaint(cachedGrad("w_helm_" + themeKey, -24, -198, primary.brighter(), 24, -142, dark));
        g.fill(new RoundRectangle2D.Double(-24, -196, 48, 52, 20, 20));
        g.setColor(trim);
        g.setStroke(STROKE_3_0);
        g.draw(new RoundRectangle2D.Double(-24, -196, 48, 52, 20, 20));

        // Helmet crest / horns selected via theme key lookup.
        HELM_ACCENTS.getOrDefault(themeKey, HeroRenderer::drawFirePlume)
                .paint(g, trim, glow, capeWave);

        // Dark visor slit + glowing eyes.
        g.setColor(new Color(14, 18, 28));
        g.fill(new RoundRectangle2D.Double(-10, -176, 30, 14, 6, 6));
        g.setColor(glow);
        g.fill(new Ellipse2D.Double(4, -173, 10, 7));
        g.fill(new Ellipse2D.Double(-6, -173, 7, 6));
    }

    private static void drawFirePlume(Graphics2D g, Color trim, Color glow, double capeWave) {
        GeneralPath plume = new GeneralPath();
        plume.moveTo(-4, -196);
        plume.quadTo(-18, -228, -32 + capeWave * 0.6, -214);
        plume.quadTo(-8, -206, 10, -196);
        plume.closePath();
        g.setColor(glow);
        g.fill(plume);
    }

    private static void drawIceHorns(Graphics2D g, Color trim, Color glow, double capeWave) {
        g.setColor(trim);
        g.fill(new Polygon(new int[]{-16, -32, -8}, new int[]{-190, -218, -196}, 3));
        g.fill(new Polygon(new int[]{10, 26, 18}, new int[]{-192, -218, -184}, 3));
    }

    private static void drawMageBody(Graphics2D g, Color primary, Color dark,
                                     Color trim, Color glow, String themeKey,
                                     boolean sharpened, double time) {
        double robeWave = Math.sin(time * 3.0 + 1.0) * 6;

        // Sweeping outer robe.
        GeneralPath robe = new GeneralPath();
        robe.moveTo(-24, -142);
        robe.lineTo(24, -142);
        robe.quadTo(38, -72, 46 + robeWave * 0.4, -6);
        robe.quadTo(0, 6, -48 + robeWave, -8);
        robe.quadTo(-38, -74, -24, -142);
        robe.closePath();
        g.setPaint(cachedGrad("m_robe_" + themeKey, -30, -142, primary, 30, 0, dark));
        g.fill(robe);
        g.setColor(trim);
        g.setStroke(STROKE_2_8);
        g.draw(robe);

        // Inner sash panel.
        GeneralPath sash = new GeneralPath();
        sash.moveTo(-8, -140);
        sash.lineTo(12, -140);
        sash.lineTo(18, -4);
        sash.lineTo(-14, -4);
        sash.closePath();
        g.setColor(new Color(255, 255, 255, 42));
        g.fill(sash);
        g.setColor(glow);
        g.fill(new Polygon(new int[]{2, 12, 2, -8}, new int[]{-112, -92, -72, -92}, 4));

        // Mantle collar.
        g.setColor(dark);
        g.fill(new Arc2D.Double(-38, -158, 76, 42, 180, 180, Arc2D.CHORD));
        g.setColor(trim);
        g.setStroke(new BasicStroke(2.5f));
        g.draw(new Arc2D.Double(-38, -158, 76, 42, 180, 180, Arc2D.OPEN));

        // Raised casting arm.
        g.setColor(primary.darker());
        g.fill(new RoundRectangle2D.Double(14, -128, 34, 22, 10, 10));
        g.setColor(trim);
        g.fill(new Ellipse2D.Double(36, -124, 15, 15));

        // Weapon selected via theme key lookup (no faction conditionals).
        MAGE_WEAPONS.getOrDefault(themeKey, HeroRenderer::drawPyreStaff)
                .paint(g, 44, -112, sharpened, time);

        // Pointed elemental hood.
        GeneralPath hood = new GeneralPath();
        hood.moveTo(-26, -142);
        hood.quadTo(-34, -184, -10, -214);
        hood.quadTo(22, -196, 26, -142);
        hood.closePath();
        g.setPaint(cachedGrad("m_hood_" + themeKey, -26, -206, primary.brighter(), 26, -142, dark));
        g.fill(hood);
        g.setColor(trim);
        g.setStroke(STROKE_2_8);
        g.draw(hood);

        // Shadowed face inside hood + bright elemental eyes.
        g.setColor(new Color(14, 16, 26));
        g.fill(new Ellipse2D.Double(-10, -182, 32, 34));
        g.setColor(glow);
        g.fill(new Ellipse2D.Double(8, -169, 9, 6));
        g.fill(new Ellipse2D.Double(-3, -169, 8, 6));

        // Floating elemental orb near the back shoulder (reuses cached RadialGradientPaint).
        double orbY = -168 + Math.sin(time * 4.2) * 6;
        g.translate(-40, orbY);
        g.setPaint("fire".equals(themeKey) ? ORB_GLOW_FIRE : ORB_GLOW_ICE);
        g.fill(new Ellipse2D.Double(-18, -18, 36, 36));
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(-5, -5, 10, 10));
        g.translate(40, -orbY);
    }

    private static void drawFlameSword(Graphics2D g, double hx, double hy, boolean sharpened, double time) {
        Graphics2D wg = (Graphics2D) g.create();
        wg.translate(hx, hy);
        wg.rotate(-0.42);

        // Hilt & guard.
        wg.setColor(new Color(88, 52, 32));
        wg.fill(new RoundRectangle2D.Double(-5, 0, 10, 24, 4, 4));
        wg.setColor(new Color(255, 200, 74));
        wg.fill(new RoundRectangle2D.Double(-18, -6, 36, 9, 4, 4));

        // Blade glow (reuses cached RadialGradientPaint).
        double glowR = sharpened ? 46 : 26;
        wg.setPaint(sharpened ? SWORD_GLOW_SHARP : SWORD_GLOW_NORMAL);
        wg.fill(new Ellipse2D.Double(-glowR, -58 - glowR, glowR * 2, glowR * 2));

        // Blade body.
        GeneralPath blade = new GeneralPath();
        blade.moveTo(-7, -6);
        blade.lineTo(-10, -76);
        blade.lineTo(0, -106);
        blade.lineTo(10, -76);
        blade.lineTo(7, -6);
        blade.closePath();
        wg.setPaint(cachedGrad(sharpened ? "blade_sharp" : "blade_norm", 0, -6, new Color(235, 92, 32), 0, -106,
                sharpened ? new Color(255, 252, 200) : new Color(255, 214, 96)));
        wg.fill(blade);
        wg.setColor(sharpened ? Color.WHITE : new Color(255, 232, 160));
        wg.setStroke(sharpened ? STROKE_3_0 : STROKE_1_8);
        wg.draw(blade);

        if (sharpened) {
            drawSharpSparkle(wg, 0, -96, time);
        }
        wg.dispose();
    }

    private static void drawFrostAxe(Graphics2D g, double hx, double hy, boolean sharpened, double time) {
        Graphics2D wg = (Graphics2D) g.create();
        wg.translate(hx, hy);
        wg.rotate(-0.32);

        // Shaft.
        wg.setColor(new Color(62, 78, 108));
        wg.fill(new RoundRectangle2D.Double(-5, -102, 10, 128, 4, 4));
        wg.setColor(new Color(180, 224, 255));
        wg.setStroke(new BasicStroke(2f));
        wg.drawLine(0, -100, 0, 22);

        // Sharp glow.
        if (sharpened) {
            wg.setPaint(AXE_GLOW_SHARP);
            wg.fill(new Ellipse2D.Double(-30, -120, 88, 88));
        }

        // Twin icy axe head.
        GeneralPath axe = new GeneralPath();
        axe.moveTo(0, -86);
        axe.quadTo(34, -106, 40, -76);
        axe.quadTo(34, -44, 0, -64);
        axe.quadTo(-26, -48, -28, -76);
        axe.quadTo(-26, -100, 0, -86);
        axe.closePath();
        wg.setPaint(cachedGrad("axe_head", -24, -100, new Color(108, 198, 255), 38, -50, new Color(220, 248, 255)));
        wg.fill(axe);
        wg.setColor(sharpened ? Color.WHITE : new Color(190, 238, 255));
        wg.setStroke(sharpened ? STROKE_3_0 : STROKE_2_0);
        wg.draw(axe);

        if (sharpened) {
            drawSharpSparkle(wg, 32, -76, time);
        }
        wg.dispose();
    }

    private static void drawPyreStaff(Graphics2D g, double hx, double hy, boolean sharpened, double time) {
        Graphics2D wg = (Graphics2D) g.create();
        wg.translate(hx, hy);
        wg.rotate(0.12);

        wg.setColor(new Color(88, 44, 30));
        wg.fill(new RoundRectangle2D.Double(-4, -92, 8, 200, 4, 4));
        wg.setColor(new Color(255, 194, 78));
        wg.fill(new Arc2D.Double(-18, -118, 36, 36, 170, 200, Arc2D.OPEN));

        double r = sharpened ? 36 : 24;
        wg.setPaint(sharpened ? PYRE_GLOW_SHARP : PYRE_GLOW_NORMAL);
        wg.fill(new Ellipse2D.Double(-r, -108 - r, r * 2, r * 2));

        drawFlameIcon(wg, 0, -108, sharpened ? 16 : 12, time);
        if (sharpened) {
            drawSharpSparkle(wg, 0, -128, time);
        }
        wg.dispose();
    }

    private static void drawGlacierWand(Graphics2D g, double hx, double hy, boolean sharpened, double time) {
        Graphics2D wg = (Graphics2D) g.create();
        wg.translate(hx, hy);
        wg.rotate(0.12);

        wg.setColor(new Color(140, 196, 236));
        wg.fill(new RoundRectangle2D.Double(-3.5, -78, 7, 178, 4, 4));

        double r = sharpened ? 36 : 24;
        wg.setPaint(sharpened ? GLACIER_GLOW_SHARP : GLACIER_GLOW_NORMAL);
        wg.fill(new Ellipse2D.Double(-r, -96 - r, r * 2, r * 2));

        // Floating crystal diamond.
        wg.setColor(new Color(196, 244, 255));
        wg.fill(new Polygon(new int[]{0, 12, 0, -12}, new int[]{-114, -96, -78, -96}, 4));
        wg.setColor(Color.WHITE);
        wg.setStroke(sharpened ? STROKE_2_5 : STROKE_1_5);
        wg.draw(new Polygon(new int[]{0, 12, 0, -12}, new int[]{-114, -96, -78, -96}, 4));
        if (sharpened) {
            drawSharpSparkle(wg, 0, -118, time);
        }
        wg.dispose();
    }

    private static void drawSharpSparkle(Graphics2D g, double x, double y, double time) {
        double s = 10 + Math.sin(time * 9) * 3;
        g.setColor(new Color(255, 252, 196));
        g.setStroke(STROKE_2_5_ROUND);
        g.drawLine((int) (x - s), (int) y, (int) (x + s), (int) y);
        g.drawLine((int) x, (int) (y - s), (int) x, (int) (y + s));
    }

    private static void drawEquippedShield(Graphics2D g, double time) {
        double pulse = 0.72 + 0.16 * Math.sin(time * 4.5);
        g.setColor(new Color(88, 224, 255, (int) (72 * pulse)));
        g.fill(new Arc2D.Double(14, -184, 72, 162, -75, 150, Arc2D.OPEN));
        g.setColor(new Color(180, 246, 255, (int) (220 * pulse)));
        g.setStroke(STROKE_4_5_ROUND);
        g.draw(new Arc2D.Double(14, -184, 72, 162, -75, 150, Arc2D.OPEN));
        g.setColor(new Color(255, 255, 255, 160));
        g.setStroke(STROKE_2_0);
        g.draw(new Arc2D.Double(22, -166, 56, 126, -50, 90, Arc2D.OPEN));
    }

    private static void drawStateOverlay(Graphics2D g, String stateName, double cx, double footY,
                                         double scale, double time) {
        // Pure map lookup (zero if/else or switch on state type).
        STATUS_OVERLAYS.getOrDefault(stateName, HeroRenderer::drawNoOverlay)
                .paint(g, cx, footY, scale, time);
    }

    @FunctionalInterface
    private interface OverlayPainter {
        void paint(Graphics2D g, double cx, double footY, double scale, double time);
    }

    private static final Map<String, OverlayPainter> STATUS_OVERLAYS = Map.of(
            "Burning", HeroRenderer::drawBurningOverlay,
            "Frozen", HeroRenderer::drawFrozenOverlay
    );

    private static void drawNoOverlay(Graphics2D g, double cx, double footY, double scale, double time) {
        // No overlay in Normal or Defeated states.
    }

    private static void drawBurningOverlay(Graphics2D g, double cx, double footY, double scale, double time) {
        for (int i = 0; i < 6; i++) {
            double phase = time * 4.5 + i * 1.1;
            double offset = Math.sin(phase) * 34 * scale;
            double yOff = ((phase * 38) % 150) * scale;
            double r = (10 + 5 * Math.cos(phase * 1.3)) * scale;
            g.setColor(i % 2 == 0 ? new Color(255, 118, 34, 180) : new Color(255, 214, 72, 170));
            g.fill(new Ellipse2D.Double(cx + offset - r / 2, footY - 26 * scale - yOff - r / 2, r, r * 1.4));
        }
    }

    private static void drawFrozenOverlay(Graphics2D g, double cx, double footY, double scale, double time) {
        double w = 112 * scale;
        double h = 152 * scale;
        GeneralPath crystal = new GeneralPath();
        crystal.moveTo(cx - w * 0.48, footY + 4 * scale);
        crystal.lineTo(cx - w * 0.56, footY - h * 0.55);
        crystal.lineTo(cx - w * 0.22, footY - h * 0.98);
        crystal.lineTo(cx + w * 0.20, footY - h * 0.90);
        crystal.lineTo(cx + w * 0.54, footY - h * 0.46);
        crystal.lineTo(cx + w * 0.46, footY + 4 * scale);
        crystal.closePath();

        g.setColor(new Color(148, 224, 255, 92));
        g.fill(crystal);
        g.setColor(new Color(220, 248, 255, 215));
        g.setStroke(new BasicStroke((float) (2.5 * scale)));
        g.draw(crystal);

        // Specular diagonal sheen.
        g.setColor(new Color(255, 255, 255, 110 + (int) (30 * Math.sin(time * 3))));
        g.setStroke(new BasicStroke((float) (4.0 * scale)));
        g.drawLine((int) (cx - w * 0.30), (int) (footY - h * 0.72),
                (int) (cx + w * 0.08), (int) (footY - h * 0.22));
    }

    /**
     * Draws ONLY the hero's name, health bar, and status icon above the character.
     */
    public static void drawOverheadHud(Graphics2D g, Hero hero, double cx, double topY,
                                       double scale, double displayedHp, double time) {
        double barW = 142 * scale;
        double barH = 16 * scale;
        double iconR = 14 * scale;
        double barX = cx - barW / 2 - iconR * 0.6;
        double barY = topY + 22 * scale;

        // Name label with soft dark shadow for high contrast against any sky.
        Font nameFont = NAME_FONT_CACHE.computeIfAbsent(Math.max(12, (int) (16 * scale)),
                s -> new Font("SansSerif", Font.BOLD, s));
        g.setFont(nameFont);
        FontMetrics fm = g.getFontMetrics();
        String name = hero.getName();
        int nameX = (int) (cx - fm.stringWidth(name) / 2.0);
        int nameY = (int) (topY + 14 * scale);
        g.setColor(new Color(0, 0, 0, 170));
        g.drawString(name, nameX + 1, nameY + 2);
        g.setColor(hero.isAlive() ? Color.WHITE : new Color(180, 184, 192));
        g.drawString(name, nameX, nameY);

        // Health bar background.
        g.setColor(new Color(14, 18, 26, 220));
        g.fill(new RoundRectangle2D.Double(barX - 2, barY - 2, barW + 4, barH + 4, 10 * scale, 10 * scale));

        double ratio = hero.getMaxHp() > 0 ? Math.max(0, Math.min(1, displayedHp / hero.getMaxHp())) : 0;
        double actualRatio = hero.getMaxHp() > 0 ? Math.max(0, Math.min(1, (double) hero.getHp() / hero.getMaxHp())) : 0;

        // Trailing white drain bar when taking damage.
        if (ratio > actualRatio) {
            g.setColor(new Color(255, 240, 200, 210));
            g.fill(new RoundRectangle2D.Double(barX, barY, barW * ratio, barH, 8 * scale, 8 * scale));
        }

        // Main HP fill from faction theme lookup.
        Color hpColor = ThemeColors.toColor(ThemeColors.themeOf(hero.getFaction()).hpBar());
        if (actualRatio < 0.30) {
            hpColor = new Color(224, 52, 62);
        }
        if (actualRatio > 0) {
            g.setColor(hpColor);
            g.fill(new RoundRectangle2D.Double(barX, barY, barW * actualRatio, barH, 8 * scale, 8 * scale));
        }

        g.setColor(new Color(255, 255, 255, 190));
        g.setStroke(new BasicStroke((float) (1.5 * scale)));
        g.draw(new RoundRectangle2D.Double(barX - 1, barY - 1, barW + 2, barH + 2, 10 * scale, 10 * scale));

        // Crisp numeric HP inside bar.
        Font hpFont = HP_FONT_CACHE.computeIfAbsent(Math.max(10, (int) (11 * scale)),
                s -> new Font("SansSerif", Font.BOLD, s));
        g.setFont(hpFont);
        FontMetrics hfm = g.getFontMetrics();
        String hpText = hero.getHp() + "/" + hero.getMaxHp();
        int tx = (int) (barX + (barW - hfm.stringWidth(hpText)) / 2.0);
        int ty = (int) (barY + (barH + hfm.getAscent() - hfm.getDescent()) / 2.0);
        g.setColor(new Color(0, 0, 0, 180));
        g.drawString(hpText, tx + 1, ty + 1);
        g.setColor(Color.WHITE);
        g.drawString(hpText, tx, ty);

        // Status icon circle right beside the health bar.
        double iconCx = barX + barW + iconR + 8 * scale;
        double iconCy = barY + barH / 2;
        String stateName = hero.getStateName();

        g.setColor(STATUS_BG_COLORS.getOrDefault(stateName, new Color(84, 88, 96)));
        g.fill(new Ellipse2D.Double(iconCx - iconR, iconCy - iconR, iconR * 2, iconR * 2));
        g.setColor(hero.isFreezeImmune() ? new Color(210, 248, 255) : new Color(255, 255, 255, 210));
        g.setStroke(new BasicStroke((float) ((hero.isFreezeImmune() ? 2.8 : 1.8) * scale)));
        g.draw(new Ellipse2D.Double(iconCx - iconR, iconCy - iconR, iconR * 2, iconR * 2));

        STATUS_PAINTERS.getOrDefault(stateName, HeroRenderer::drawNormalIcon)
                .paint(g, iconCx, iconCy, iconR * 0.68, time);
    }

    /**
     * Draws one action card icon (Strike, Storm, Sword, Shield).
     */
    public static void drawActionIcon(Graphics2D g, ActionType type, Faction faction,
                                      double cx, double cy, double size, double time) {
        FactionTheme theme = ThemeColors.themeOf(faction);
        Color accent = ThemeColors.toColor(theme.accent());
        switch (type) {
            case SINGLE_ATTACK:
                g.setColor(accent);
                g.setStroke(new BasicStroke((float) (size * 0.16), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine((int) (cx - size * 0.55), (int) (cy + size * 0.5),
                        (int) (cx + size * 0.55), (int) (cy - size * 0.5));
                STRIKE_EMBLEMS.getOrDefault(theme.key(), HeroRenderer::drawFlameIcon)
                        .paint(g, cx + size * 0.28, cy - size * 0.28, size * 0.42, time);
                break;
            case TEAM_ATTACK:
                g.setColor(accent);
                g.setStroke(new BasicStroke((float) (size * 0.12), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Arc2D.Double(cx - size * 0.65, cy - size * 0.65, size * 1.3, size * 1.3,
                        (time * 90) % 360, 120, Arc2D.OPEN));
                g.draw(new Arc2D.Double(cx - size * 0.65, cy - size * 0.65, size * 1.3, size * 1.3,
                        (time * 90 + 180) % 360, 120, Arc2D.OPEN));
                g.setColor(Color.WHITE);
                g.fill(new Ellipse2D.Double(cx - size * 0.22, cy - size * 0.22, size * 0.44, size * 0.44));
                break;
            case SHARP_WEAPON:
                Graphics2D sg = (Graphics2D) g.create();
                sg.translate(cx, cy);
                sg.rotate(0.75);
                sg.setColor(new Color(255, 224, 110));
                sg.fill(new Polygon(new int[]{0, (int) (size * 0.18), 0, (int) (-size * 0.18)},
                        new int[]{(int) (-size * 0.72), (int) (size * 0.16), (int) (size * 0.30), (int) (size * 0.16)}, 4));
                sg.setColor(Color.WHITE);
                sg.fill(new RoundRectangle2D.Double(-size * 0.32, size * 0.18, size * 0.64, size * 0.12, 4, 4));
                sg.setColor(new Color(148, 92, 52));
                sg.fill(new RoundRectangle2D.Double(-size * 0.08, size * 0.28, size * 0.16, size * 0.36, 4, 4));
                sg.dispose();
                break;
            case SHIELD:
                GeneralPath shield = new GeneralPath();
                shield.moveTo(cx, cy - size * 0.64);
                shield.lineTo(cx + size * 0.56, cy - size * 0.36);
                shield.quadTo(cx + size * 0.52, cy + size * 0.28, cx, cy + size * 0.66);
                shield.quadTo(cx - size * 0.52, cy + size * 0.28, cx - size * 0.56, cy - size * 0.36);
                shield.closePath();
                g.setColor(new Color(74, 198, 240));
                g.fill(shield);
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke((float) (size * 0.10)));
                g.draw(shield);
                break;
        }
    }

    public static void drawNormalIcon(Graphics2D g, double cx, double cy, double r, double time) {
        g.setColor(new Color(220, 255, 232));
        g.setStroke(new BasicStroke((float) Math.max(1.8, r * 0.28), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine((int) (cx - r * 0.48), (int) (cy + r * 0.05), (int) (cx - r * 0.10), (int) (cy + r * 0.44));
        g.drawLine((int) (cx - r * 0.10), (int) (cy + r * 0.44), (int) (cx + r * 0.55), (int) (cy - r * 0.36));
    }

    public static void drawFlameIcon(Graphics2D g, double cx, double cy, double r, double time) {
        double flicker = Math.sin(time * 10) * r * 0.08;
        GeneralPath flame = new GeneralPath();
        flame.moveTo(cx, cy + r * 0.95);
        flame.quadTo(cx + r * 0.85, cy + r * 0.45, cx + r * 0.35, cy - r * 0.35);
        flame.quadTo(cx + flicker, cy - r * 0.98, cx - r * 0.35, cy - r * 0.28);
        flame.quadTo(cx - r * 0.85, cy + r * 0.45, cx, cy + r * 0.95);
        flame.closePath();
        g.setColor(new Color(255, 190, 62));
        g.fill(flame);
        g.setColor(new Color(255, 250, 190));
        g.fill(new Ellipse2D.Double(cx - r * 0.28, cy + r * 0.05, r * 0.56, r * 0.65));
    }

    public static void drawSnowflakeIcon(Graphics2D g, double cx, double cy, double r, double time) {
        g.setColor(new Color(236, 252, 255));
        g.setStroke(new BasicStroke((float) Math.max(1.6, r * 0.22), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 3; i++) {
            double angle = Math.PI * i / 3.0;
            double dx = Math.cos(angle) * r * 0.85;
            double dy = Math.sin(angle) * r * 0.85;
            g.drawLine((int) (cx - dx), (int) (cy - dy), (int) (cx + dx), (int) (cy + dy));
        }
    }

    public static void drawDefeatedIcon(Graphics2D g, double cx, double cy, double r, double time) {
        g.setColor(new Color(220, 224, 232));
        g.setStroke(new BasicStroke((float) Math.max(1.8, r * 0.28), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine((int) (cx - r * 0.52), (int) (cy - r * 0.52), (int) (cx + r * 0.52), (int) (cy + r * 0.52));
        g.drawLine((int) (cx + r * 0.52), (int) (cy - r * 0.52), (int) (cx - r * 0.52), (int) (cy + r * 0.52));
    }
}
