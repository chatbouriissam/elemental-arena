package arena.ui;

import arena.composite.Team;
import arena.game.ActionResult;
import arena.game.ActionResult.TurnStartDamage;
import arena.game.BattleEngine;
import arena.model.ActionType;
import arena.model.Faction;
import arena.model.FactionTheme;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Manages animated battlefield visuals: ambient elemental weather, burst particles,
 * floating combat numbers, hit flashes, defeat fades, smoothed HP bars, camera shake,
 * and active action animations.
 */
class ArenaAnimator {

    static class ActiveAnimation {
        boolean isPlayerActor;
        int actorIndex;
        ActionType type;
        int targetIndex;
        Faction faction;
        double elapsed;
        double duration;
        boolean impactTriggered;
        ActionResult result;
        String pendingEventMessage;
    }

    private static class AmbientParticle {
        double x, y, vx, vy, size, alpha;
        Color color;
        boolean rising;
    }

    private static final AlphaComposite[] ALPHA_STEPS = new AlphaComposite[33];
    static {
        for (int i = 0; i < ALPHA_STEPS.length; i++) {
            ALPHA_STEPS[i] = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, i / 32f);
        }
    }

    private static AlphaComposite alphaOf(float alpha) {
        int idx = Math.max(0, Math.min(32, Math.round(alpha * 32f)));
        return ALPHA_STEPS[idx];
    }

    private final Ellipse2D.Double scratchEllipse = new Ellipse2D.Double();
    private final java.util.Map<Integer, Font> floatFontCache = new java.util.HashMap<>();
    private final java.util.Map<Integer, BasicStroke> strokeCache = new java.util.HashMap<>();
    private Faction cachedWaveFaction;
    private float cachedWaveRadius = -1f;
    private RadialGradientPaint cachedWavePaint;
    private final Point2D.Double waveCenter = new Point2D.Double(0, 0);

    private Font floatFont(int size) {
        return floatFontCache.computeIfAbsent(size, s -> new Font("SansSerif", Font.BOLD, s));
    }

    private BasicStroke strokeOf(float width) {
        int key = Math.round(width * 4f);
        return strokeCache.computeIfAbsent(key, k -> new BasicStroke(k / 4f));
    }

    private static class BurstParticle {
        double x, y, vx, vy, size, life, maxLife;
        Color color;
    }

    private static class FloatingText {
        String text;
        double x, y, vy, life, maxLife;
        Color color;
        int fontSize;
    }

    private final Random random;
    private final List<AmbientParticle> ambientParticles = new ArrayList<>();
    private final List<BurstParticle> burstParticles = new ArrayList<>();
    private final List<FloatingText> floatingTexts = new ArrayList<>();

    private final double[] displayedPlayerHp = new double[2];
    private final double[] displayedEnemyHp = new double[2];
    private final float[] playerHitFlash = new float[2];
    private final float[] enemyHitFlash = new float[2];
    private final float[] playerDeathFade = {1f, 1f};
    private final float[] enemyDeathFade = {1f, 1f};

    private ActiveAnimation activeAnim = null;
    private double time = 0;
    private double shakeStrength = 0;
    private String lastEventMessage = "";
    private double lastEventTimer = 0;

    ArenaAnimator(Random random) {
        this.random = random;
    }

    double getTime() {
        return time;
    }

    double getShakeStrength() {
        return shakeStrength;
    }

    String getLastEventMessage() {
        return lastEventMessage;
    }

    double getLastEventTimer() {
        return lastEventTimer;
    }

    ActiveAnimation getActiveAnimation() {
        return activeAnim;
    }

    void setActiveAnimation(ActiveAnimation anim) {
        this.activeAnim = anim;
    }

    double getDisplayedHp(boolean isPlayerSide, int index) {
        return isPlayerSide ? displayedPlayerHp[index] : displayedEnemyHp[index];
    }

    float getHitFlash(boolean isPlayerSide, int index) {
        return isPlayerSide ? playerHitFlash[index] : enemyHitFlash[index];
    }

    float getDeathFade(boolean isPlayerSide, int index) {
        return isPlayerSide ? playerDeathFade[index] : enemyDeathFade[index];
    }

    double getShakeOffset() {
        return (random.nextDouble() - 0.5) * shakeStrength;
    }

    void resetForMatch(BattleEngine engine, Faction playerFaction) {
        this.activeAnim = null;
        this.burstParticles.clear();
        this.floatingTexts.clear();
        this.lastEventMessage = "";
        this.lastEventTimer = 0;
        this.shakeStrength = 0;
        syncDisplayedStatsImmediately(engine);
        seedAmbientParticles(playerFaction);
    }

    void syncDisplayedStatsImmediately(BattleEngine engine) {
        for (int i = 0; i < 2; i++) {
            displayedPlayerHp[i] = engine.getPlayerTeam().getMember(i).getHp();
            displayedEnemyHp[i] = engine.getComputerTeam().getMember(i).getHp();
            playerHitFlash[i] = 0;
            enemyHitFlash[i] = 0;
            playerDeathFade[i] = 1f;
            enemyDeathFade[i] = 1f;
        }
    }

    void seedAmbientParticles(Faction playerFaction) {
        ambientParticles.clear();
        for (int i = 0; i < 70; i++) {
            AmbientParticle p = new AmbientParticle();
            resetAmbientParticle(p, playerFaction, true);
            ambientParticles.add(p);
        }
    }

    private void resetAmbientParticle(AmbientParticle p, Faction playerFaction, boolean randomY) {
        boolean onLeft = random.nextBoolean();
        Faction sideFaction = onLeft ? playerFaction : playerFaction.opposite();
        FactionTheme theme = ThemeColors.themeOf(sideFaction);
        double minX = onLeft ? 0.0 : 0.46;
        double maxX = onLeft ? 0.54 : 1.0;
        p.x = minX + random.nextDouble() * (maxX - minX);
        Color baseColor = ThemeColors.toColor(theme.ambientParticle());
        p.rising = theme.risingParticles();
        if (p.rising) {
            p.y = randomY ? random.nextDouble() : 0.96 + random.nextDouble() * 0.08;
            p.vx = (random.nextDouble() - 0.5) * 0.025;
            p.vy = -(0.04 + random.nextDouble() * 0.08);
            p.size = 2.5 + random.nextDouble() * 3.5;
            p.alpha = 0.45 + random.nextDouble() * 0.45;
        } else {
            p.y = randomY ? random.nextDouble() : -0.04;
            p.vx = (random.nextDouble() - 0.5) * 0.02;
            p.vy = 0.03 + random.nextDouble() * 0.06;
            p.size = 2.5 + random.nextDouble() * 4.0;
            p.alpha = 0.40 + random.nextDouble() * 0.45;
        }
        p.color = new Color(baseColor.getRed(), baseColor.getGreen(), baseColor.getBlue(),
                (int) (p.alpha * 255));
    }

    /**
     * Advances ambient particles, HP smoothing, flashes, bursts, floating numbers,
     * and the active action animation.
     *
     * @return true when the active animation just finished on this tick
     */
    boolean tick(double dt, BattleEngine engine, Faction playerFaction, int w, int h, double scale) {
        time += dt;

        for (AmbientParticle p : ambientParticles) {
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            if (p.y < -0.06 || p.y > 1.06 || p.x < -0.05 || p.x > 1.05) {
                resetAmbientParticle(p, playerFaction, false);
            }
        }

        Team pt = engine.getPlayerTeam();
        Team et = engine.getComputerTeam();
        for (int i = 0; i < 2; i++) {
            displayedPlayerHp[i] += (pt.getMember(i).getHp() - displayedPlayerHp[i]) * Math.min(1.0, dt * 8.0);
            displayedEnemyHp[i] += (et.getMember(i).getHp() - displayedEnemyHp[i]) * Math.min(1.0, dt * 8.0);
            playerHitFlash[i] = Math.max(0f, playerHitFlash[i] - (float) (dt * 3.8));
            enemyHitFlash[i] = Math.max(0f, enemyHitFlash[i] - (float) (dt * 3.8));
            if (!pt.getMember(i).isAlive()) {
                playerDeathFade[i] = Math.max(0.32f, playerDeathFade[i] - (float) (dt * 1.4));
            }
            if (!et.getMember(i).isAlive()) {
                enemyDeathFade[i] = Math.max(0.32f, enemyDeathFade[i] - (float) (dt * 1.4));
            }
        }

        shakeStrength = Math.max(0, shakeStrength - dt * 28);
        if (lastEventTimer > 0) {
            lastEventTimer = Math.max(0, lastEventTimer - dt);
        }

        Iterator<BurstParticle> pit = burstParticles.iterator();
        while (pit.hasNext()) {
            BurstParticle p = pit.next();
            p.life += dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.vy += 180 * dt;
            if (p.life >= p.maxLife) {
                pit.remove();
            }
        }

        Iterator<FloatingText> fit = floatingTexts.iterator();
        while (fit.hasNext()) {
            FloatingText ft = fit.next();
            ft.life += dt;
            ft.y += ft.vy * dt;
            ft.vy *= 0.96;
            if (ft.life >= ft.maxLife) {
                fit.remove();
            }
        }

        if (activeAnim != null) {
            activeAnim.elapsed += dt;
            if (!activeAnim.impactTriggered && activeAnim.elapsed >= activeAnim.duration * 0.42) {
                activeAnim.impactTriggered = true;
                triggerImpact(activeAnim, engine, w, h, scale);
            }
            if (activeAnim.elapsed >= activeAnim.duration) {
                activeAnim = null;
                return true;
            }
        }
        return false;
    }

    void showEvent(String message) {
        if (message != null && !message.isEmpty()) {
            this.lastEventMessage = message;
            this.lastEventTimer = 3.2;
        }
    }

    void triggerImpact(ActiveAnimation anim, BattleEngine engine, int w, int h, double scale) {
        Color elemColor = ThemeColors.toColor(ThemeColors.themeOf(anim.faction).accent());
        showEvent(anim.pendingEventMessage);

        ActionResult result = anim.result;
        float[] targetFlash = anim.isPlayerActor ? enemyHitFlash : playerHitFlash;

        if (anim.type == ActionType.SINGLE_ATTACK) {
            Point2D.Double pos = ArenaCanvas.getHeroCenter(w, h, !anim.isPlayerActor, anim.targetIndex);
            int dmg = result.directDamageFor(anim.targetIndex);
            targetFlash[anim.targetIndex] = 1f;
            shakeStrength = Math.max(shakeStrength, 10 * scale);
            spawnBurst(pos.x, pos.y - 70 * scale, elemColor, 26, scale);
            spawnFloatingText(dmg > 0 ? "-" + dmg : "BLOCKED",
                    pos.x, pos.y - 165 * scale, dmg > 0 ? Color.WHITE : new Color(160, 238, 255),
                    (int) (30 * scale));
        } else if (anim.type == ActionType.TEAM_ATTACK) {
            shakeStrength = Math.max(shakeStrength, 14 * scale);
            for (int i = 0; i < 2; i++) {
                if (result.wasTargetHit(i)) {
                    int dmg = result.directDamageFor(i);
                    Point2D.Double pos = ArenaCanvas.getHeroCenter(w, h, !anim.isPlayerActor, i);
                    targetFlash[i] = 1f;
                    spawnBurst(pos.x, pos.y - 70 * scale, elemColor, 22, scale);
                    spawnFloatingText(dmg > 0 ? "-" + dmg : "BLOCKED",
                            pos.x, pos.y - 165 * scale, dmg > 0 ? elemColor.brighter() : new Color(160, 238, 255),
                            (int) (28 * scale));
                }
            }
        } else if (anim.type == ActionType.SHARP_WEAPON) {
            Point2D.Double pos = ArenaCanvas.getHeroCenter(w, h, anim.isPlayerActor, anim.actorIndex);
            spawnBurst(pos.x, pos.y - 90 * scale, new Color(255, 224, 96), 20, scale);
            spawnFloatingText("+8 ATK", pos.x, pos.y - 175 * scale, new Color(255, 228, 108), (int) (28 * scale));
        } else if (anim.type == ActionType.SHIELD) {
            Point2D.Double pos = ArenaCanvas.getHeroCenter(w, h, anim.isPlayerActor, anim.actorIndex);
            spawnBurst(pos.x, pos.y - 80 * scale, new Color(102, 228, 255), 20, scale);
            spawnFloatingText("SHIELD!", pos.x, pos.y - 175 * scale, new Color(148, 240, 255), (int) (28 * scale));
        }
    }

    void showTurnStartDamages(List<TurnStartDamage> ticks, int w, int h, double scale) {
        if (ticks == null || ticks.isEmpty()) {
            return;
        }
        Color burnColor = new Color(255, 168, 56);
        for (TurnStartDamage tick : ticks) {
            Point2D.Double pos = ArenaCanvas.getHeroCenter(w, h, tick.isPlayerSide(), tick.heroIndex());
            spawnBurst(pos.x, pos.y - 85 * scale, burnColor, 14, scale);
            spawnFloatingText("-" + tick.damage() + " BURN",
                    pos.x, pos.y - 195 * scale, burnColor, (int) (24 * scale));
        }
    }

    private void spawnBurst(double x, double y, Color color, int count, double scale) {
        for (int i = 0; i < count; i++) {
            BurstParticle p = new BurstParticle();
            double angle = random.nextDouble() * Math.PI * 2;
            double speed = (65 + random.nextDouble() * 210) * scale;
            p.x = x;
            p.y = y;
            p.vx = Math.cos(angle) * speed;
            p.vy = Math.sin(angle) * speed - 60 * scale;
            p.size = (5 + random.nextDouble() * 8) * scale;
            p.maxLife = 0.35 + random.nextDouble() * 0.35;
            p.color = color;
            burstParticles.add(p);
        }
    }

    private void spawnFloatingText(String text, double x, double y, Color color, int fontSize) {
        FloatingText ft = new FloatingText();
        ft.text = text;
        ft.x = x;
        ft.y = y;
        ft.vy = -72;
        ft.maxLife = 0.85;
        ft.color = color;
        ft.fontSize = Math.max(18, fontSize);
        floatingTexts.add(ft);
    }

    void drawAmbientParticles(Graphics2D g, int w, int h) {
        for (AmbientParticle p : ambientParticles) {
            g.setColor(p.color);
            scratchEllipse.setFrame(p.x * w, p.y * h, p.size, p.size);
            g.fill(scratchEllipse);
        }
    }

    void drawActiveEffects(Graphics2D g, int w, int h, double scale) {
        if (activeAnim == null) {
            return;
        }
        double p = activeAnim.elapsed / activeAnim.duration;
        Color elem = ThemeColors.toColor(ThemeColors.themeOf(activeAnim.faction).accent());

        if (activeAnim.type == ActionType.TEAM_ATTACK) {
            double startX = activeAnim.isPlayerActor ? w * 0.25 : w * 0.75;
            double endX = activeAnim.isPlayerActor ? w * 0.88 : w * 0.12;
            double wx = startX + (endX - startX) * p;
            float alpha = (float) Math.sin(p * Math.PI);
            float radius = (float) (200 * scale);
            if (cachedWavePaint == null || cachedWaveFaction != activeAnim.faction
                    || Math.abs(cachedWaveRadius - radius) > 1f) {
                cachedWaveFaction = activeAnim.faction;
                cachedWaveRadius = radius;
                cachedWavePaint = new RadialGradientPaint(waveCenter, radius,
                        new float[]{0f, 1f},
                        new Color[]{new Color(elem.getRed(), elem.getGreen(), elem.getBlue(), 190),
                                new Color(elem.getRed(), elem.getGreen(), elem.getBlue(), 0)});
            }
            Graphics2D eg = (Graphics2D) g.create();
            eg.setComposite(alphaOf(alpha));
            eg.translate(wx, h * 0.56);
            eg.setPaint(cachedWavePaint);
            scratchEllipse.setFrame(-radius, -140 * scale, radius * 2, 280 * scale);
            eg.fill(scratchEllipse);
            eg.dispose();
        } else if (activeAnim.type == ActionType.SHIELD) {
            Point2D.Double pos = ArenaCanvas.getHeroCenter(w, h, activeAnim.isPlayerActor, activeAnim.actorIndex);
            double r = (55 + p * 120) * scale;
            g.setComposite(alphaOf((float) Math.max(0, 1 - p)));
            g.setColor(new Color(120, 232, 255, 220));
            g.setStroke(strokeOf((float) (6 * scale)));
            scratchEllipse.setFrame(pos.x - r, pos.y - 95 * scale - r, r * 2, r * 2);
            g.draw(scratchEllipse);
            g.setComposite(AlphaComposite.SrcOver);
        } else if (activeAnim.type == ActionType.SHARP_WEAPON) {
            Point2D.Double pos = ArenaCanvas.getHeroCenter(w, h, activeAnim.isPlayerActor, activeAnim.actorIndex);
            double r = (45 + p * 110) * scale;
            g.setComposite(alphaOf((float) Math.max(0, 1 - p)));
            g.setColor(new Color(255, 224, 102, 220));
            g.setStroke(strokeOf((float) (5 * scale)));
            scratchEllipse.setFrame(pos.x - r, pos.y - 95 * scale - r, r * 2, r * 2);
            g.draw(scratchEllipse);
            g.setComposite(AlphaComposite.SrcOver);
        }
    }

    void drawBurstParticles(Graphics2D g) {
        for (BurstParticle p : burstParticles) {
            float alpha = Math.max(0f, (float) (1.0 - p.life / p.maxLife));
            g.setComposite(alphaOf(alpha));
            g.setColor(p.color);
            scratchEllipse.setFrame(p.x - p.size / 2, p.y - p.size / 2, p.size, p.size);
            g.fill(scratchEllipse);
        }
        g.setComposite(AlphaComposite.SrcOver);
    }

    void drawFloatingTexts(Graphics2D g) {
        for (FloatingText ft : floatingTexts) {
            float alpha = Math.max(0f, (float) (1.0 - ft.life / ft.maxLife));
            g.setComposite(alphaOf(alpha));
            g.setFont(floatFont(ft.fontSize));
            FontMetrics fm = g.getFontMetrics();
            int x = (int) (ft.x - fm.stringWidth(ft.text) / 2.0);
            int y = (int) ft.y;
            g.setColor(new Color(0, 0, 0, 200));
            g.drawString(ft.text, x + 2, y + 2);
            g.setColor(ft.color);
            g.drawString(ft.text, x, y);
        }
        g.setComposite(AlphaComposite.SrcOver);
    }
}
