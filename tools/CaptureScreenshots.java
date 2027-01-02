import arena.game.BattleEngine;
import arena.model.ActionType;
import arena.model.Faction;
import arena.model.GameAction;
import arena.ui.ArenaCanvas;

import javax.imageio.ImageIO;
import javax.swing.Timer;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Headless screenshot capture tool that drives the real {@link ArenaCanvas}
 * through real game actions and writes 1280x720 PNGs to {@code docs/screenshots/}.
 * Uses reflection only to stop the Swing timer and advance simulation ticks deterministically
 * (identical pixels to the running Swing window).
 */
public class CaptureScreenshots {
    private static final int W = 1280;
    private static final int H = 720;
    private static final File OUT_DIR = new File("docs/screenshots");

    public static void main(String[] args) throws Exception {
        OUT_DIR.mkdirs();

        ArenaCanvas canvas = new ArenaCanvas();
        canvas.setSize(W, H);

        Field timerF = ArenaCanvas.class.getDeclaredField("loopTimer");
        timerF.setAccessible(true);
        ((Timer) timerF.get(canvas)).stop();

        Method startMatch = ArenaCanvas.class.getDeclaredMethod("startMatch", Faction.class);
        startMatch.setAccessible(true);
        Method tick = ArenaCanvas.class.getDeclaredMethod("tick");
        tick.setAccessible(true);
        Method executeAnim = ArenaCanvas.class.getDeclaredMethod("executeAnimatedAction", GameAction.class, boolean.class);
        executeAnim.setAccessible(true);

        Field engineF = ArenaCanvas.class.getDeclaredField("engine");
        engineF.setAccessible(true);
        Field screenModeF = ArenaCanvas.class.getDeclaredField("screenMode");
        screenModeF.setAccessible(true);
        Field inputPhaseF = ArenaCanvas.class.getDeclaredField("inputPhase");
        inputPhaseF.setAccessible(true);
        Field lastTickF = ArenaCanvas.class.getDeclaredField("lastTickNanos");
        lastTickF.setAccessible(true);
        Field animatorF = ArenaCanvas.class.getDeclaredField("animator");
        animatorF.setAccessible(true);
        Object animatorObj = animatorF.get(canvas);
        Method syncStats = animatorObj.getClass().getDeclaredMethod("syncDisplayedStatsImmediately", BattleEngine.class);
        syncStats.setAccessible(true);
        Method setActiveAnim = animatorObj.getClass().getDeclaredMethod("setActiveAnimation",
                Class.forName("arena.ui.ArenaAnimator$ActiveAnimation"));
        setActiveAnim.setAccessible(true);
        Method skipPause = ArenaCanvas.class.getDeclaredMethod("skipCurrentPause");
        skipPause.setAccessible(true);
        Method showEvent = animatorObj.getClass().getDeclaredMethod("showEvent", String.class);
        showEvent.setAccessible(true);
        Method resetForMatch = animatorObj.getClass().getDeclaredMethod("resetForMatch", BattleEngine.class, Faction.class);
        resetForMatch.setAccessible(true);

        Field inputF = ArenaCanvas.class.getDeclaredField("input");
        inputF.setAccessible(true);
        Object inputObj = inputF.get(canvas);
        Method handleClick = inputObj.getClass().getDeclaredMethod("handleClick", int.class, int.class);
        handleClick.setAccessible(true);
        Field playerBoxesF = inputObj.getClass().getDeclaredField("playerHitboxes");
        playerBoxesF.setAccessible(true);

        Field hudF = ArenaCanvas.class.getDeclaredField("hud");
        hudF.setAccessible(true);
        Object hudObj = hudF.get(canvas);
        Field cardBoxesF = hudObj.getClass().getDeclaredField("cardHitboxes");
        cardBoxesF.setAccessible(true);

        // 1. Title screen (with faction & difficulty selection).
        advanceTicks(canvas, tick, lastTickF, 8);
        save(canvas, "01-title.png");

        // 2. Battle start (player as Fire, deterministic player-first).
        startMatch.invoke(canvas, Faction.FIRE);
        BattleEngine engine = (BattleEngine) engineF.get(canvas);
        engine.startNewMatch(Faction.FIRE, true);
        skipPause.invoke(canvas); // skip coin toss intro cleanly
        resetForMatch.invoke(animatorObj, engine, Faction.FIRE);
        showEvent.invoke(animatorObj, "You move first!");
        advanceTicks(canvas, tick, lastTickF, 6);
        save(canvas, "02-battle-start.png");

        // 3. Choose action (action cards visible for Fire Warrior).
        paintOnly(canvas);
        RoundRectangle2D p0 = ((RoundRectangle2D[]) playerBoxesF.get(inputObj))[0];
        handleClick.invoke(inputObj, (int) p0.getCenterX(), (int) p0.getCenterY());
        advanceTicks(canvas, tick, lastTickF, 4);
        save(canvas, "03-choose-action.png");

        // 4. Burning (Fire Warrior strikes Ice Warrior -> Burning state with flames!).
        executeAnim.invoke(canvas, GameAction.singleAttack(0, 0), true);
        advanceTicks(canvas, tick, lastTickF, 12); // mid-impact + flames visible
        save(canvas, "04-burning.png");
        finishCurrentAnim(canvas, tick, lastTickF, 15);

        // 5. Frozen (Ice Mage strikes Fire Warrior -> Frozen crystal overlay!).
        startMatch.invoke(canvas, Faction.ICE);
        engine = (BattleEngine) engineF.get(canvas);
        engine.startNewMatch(Faction.ICE, true);
        skipPause.invoke(canvas);
        resetForMatch.invoke(animatorObj, engine, Faction.ICE);
        advanceTicks(canvas, tick, lastTickF, 3);
        executeAnim.invoke(canvas, GameAction.singleAttack(1, 0), true); // Ice Mage freezes Fire Warrior
        advanceTicks(canvas, tick, lastTickF, 12);
        save(canvas, "05-frozen.png");

        // 6. Bonuses (Fire Warrior with both Sword and Shield equipped via real actions).
        startMatch.invoke(canvas, Faction.FIRE);
        engine = (BattleEngine) engineF.get(canvas);
        engine.startNewMatch(Faction.FIRE, true);
        skipPause.invoke(canvas);
        resetForMatch.invoke(animatorObj, engine, Faction.FIRE);
        // Turn 1: Fire Warrior equips Sharp Weapon
        engine.executeAction(GameAction.sharpWeapon(0));
        // Turn 2: Ice Warrior equips Sharp Weapon
        engine.executeAction(GameAction.sharpWeapon(0));
        // Turn 3: Fire Warrior equips Shield (both bonuses now active!)
        executeAnim.invoke(canvas, GameAction.shield(0), true);
        advanceTicks(canvas, tick, lastTickF, 10);
        // Select Fire Warrior afterwards to show EQUIPPED stamps on both cards!
        finishCurrentAnim(canvas, tick, lastTickF, 15);
        // Turn 4: Ice Warrior strikes Fire Mage so it's player turn 5 cleanly
        engine.executeAction(GameAction.singleAttack(0, 1));
        setPlayerChooseHero(canvas, inputPhaseF);
        syncStats.invoke(animatorObj, engine);
        paintOnly(canvas);
        p0 = ((RoundRectangle2D[]) playerBoxesF.get(inputObj))[0];
        handleClick.invoke(inputObj, (int) p0.getCenterX(), (int) p0.getCenterY());
        advanceTicks(canvas, tick, lastTickF, 5);
        save(canvas, "06-bonuses.png");

        // 7. Storm (Team Attack sweeping wave mid-animation!).
        startMatch.invoke(canvas, Faction.FIRE);
        engine = (BattleEngine) engineF.get(canvas);
        engine.startNewMatch(Faction.FIRE, true);
        skipPause.invoke(canvas);
        resetForMatch.invoke(animatorObj, engine, Faction.FIRE);
        executeAnim.invoke(canvas, GameAction.teamAttack(1), true); // Fire Mage unleashes Storm
        advanceTicks(canvas, tick, lastTickF, 12); // mid-wave impact!
        save(canvas, "07-storm.png");

        // 8. End screen (Victory reached via real game actions).
        setActiveAnim.invoke(animatorObj, new Object[]{null});
        while (!engine.isGameOver()) {
            var legal = engine.getLegalActions();
            if (legal.isEmpty()) break;
            // Pick single attack if available for crisp quick finish.
            GameAction pick = legal.stream()
                    .filter(a -> a.type() == ActionType.SINGLE_ATTACK)
                    .findFirst()
                    .orElse(legal.get(0));
            engine.executeAction(pick);
        }
        syncStats.invoke(animatorObj, engine);
        setActiveAnim.invoke(animatorObj, new Object[]{null});
        // Let ArenaCanvas transition naturally to GAME_OVER.
        inputPhaseF.set(canvas, java.util.Arrays.stream(inputPhaseF.getType().getEnumConstants())
                .filter(e -> "ENEMY_BANNER".equals(e.toString()))
                .findFirst().orElseThrow());
        advanceTicks(canvas, tick, lastTickF, 4);
        if (!"GAME_OVER".equals(screenModeF.get(canvas).toString())) {
            throw new IllegalStateException("Expected GAME_OVER screen, got " + screenModeF.get(canvas));
        }
        save(canvas, "08-end.png");

        System.out.println("Captured 8 real screenshots to " + OUT_DIR.getPath());
    }

    private static void setPlayerChooseHero(ArenaCanvas canvas, Field inputPhaseF) throws Exception {
        Object chooseHero = java.util.Arrays.stream(inputPhaseF.getType().getEnumConstants())
                .filter(e -> "CHOOSE_HERO".equals(e.toString()))
                .findFirst().orElseThrow();
        inputPhaseF.set(canvas, chooseHero);
    }

    private static void advanceTicks(ArenaCanvas canvas, Method tick, Field lastTickF, int count) throws Exception {
        for (int i = 0; i < count; i++) {
            lastTickF.setLong(canvas, System.nanoTime() - 42_000_000L);
            tick.invoke(canvas);
            paintOnly(canvas);
        }
    }

    private static void finishCurrentAnim(ArenaCanvas canvas, Method tick, Field lastTickF, int maxTicks) throws Exception {
        advanceTicks(canvas, tick, lastTickF, maxTicks);
    }

    private static void paintOnly(ArenaCanvas canvas) {
        BufferedImage tmp = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = tmp.createGraphics();
        canvas.paint(g);
        g.dispose();
    }

    private static void save(ArenaCanvas canvas, String filename) throws Exception {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        canvas.paint(g);
        g.dispose();
        File out = new File(OUT_DIR, filename);
        ImageIO.write(img, "png", out);
        System.out.println("Saved " + out.getPath() + " (" + img.getWidth() + "x" + img.getHeight() + ")");
    }
}
