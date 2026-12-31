package arena.ui;

import arena.composite.Hero;
import arena.composite.Team;
import arena.game.BattleEngine;
import arena.game.ComputerAI;
import arena.model.ActionType;
import arena.model.Faction;
import arena.model.FactionTheme;
import arena.model.GameAction;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Full-screen Java2D battlefield canvas for Elemental Arena.
 * Handles the Start screen, animated combat, clickable heroes, floating action cards,
 * guiding banner, single short event message, and Victory/Defeat screen.
 */
public class ArenaCanvas extends JPanel {

    private enum ScreenMode {
        START, BATTLE, GAME_OVER
    }

    private enum InputPhase {
        CHOOSE_HERO, CHOOSE_POWER, CHOOSE_TARGET, ANIMATING, ENEMY_TURN
    }

    private static class AmbientParticle {
        double x, y, vx, vy, size, alpha;
        Color color;
        boolean rising;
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

    private static class ActiveAnimation {
        boolean isPlayerActor;
        int actorIndex;
        ActionType type;
        int targetIndex;
        Faction faction;
        double elapsed;
        double duration;
        boolean impactTriggered;
        int[] enemyPrevHp;
        int[] playerPrevHp;
        String[] enemyPrevState;
        String[] playerPrevState;
        String pendingEventMessage;
    }

    private ScreenMode screenMode = ScreenMode.START;
    private InputPhase inputPhase = InputPhase.CHOOSE_HERO;
    private Faction playerFaction = Faction.ICE;

    private BattleEngine engine;
    private final ComputerAI computerAI = new ComputerAI();
    private final Random random = new Random();

    private int selectedHeroIndex = -1;
    private int hoveredPlayerHero = -1;
    private int hoveredEnemyHero = -1;
    private int hoveredCardIndex = -1;
    private int hoveredButtonId = -1; // 1=Ice start, 2=Fire start, 3=Play Again, 4=Switch Faction, 5=Restart

    private final double[] displayedPlayerHp = new double[2];
    private final double[] displayedEnemyHp = new double[2];
    private final float[] playerHitFlash = new float[2];
    private final float[] enemyHitFlash = new float[2];
    private final float[] playerDeathFade = {1f, 1f};
    private final float[] enemyDeathFade = {1f, 1f};

    private final RoundRectangle2D[] playerHitboxes = new RoundRectangle2D[2];
    private final RoundRectangle2D[] enemyHitboxes = new RoundRectangle2D[2];
    private final RoundRectangle2D[] cardHitboxes = new RoundRectangle2D[4];

    private RoundRectangle2D startIceBtn = new RoundRectangle2D.Double();
    private RoundRectangle2D startFireBtn = new RoundRectangle2D.Double();
    private RoundRectangle2D playAgainBtn = new RoundRectangle2D.Double();
    private RoundRectangle2D switchFactionBtn = new RoundRectangle2D.Double();
    private RoundRectangle2D restartCornerBtn = new RoundRectangle2D.Double();

    private final List<AmbientParticle> ambientParticles = new ArrayList<>();
    private final List<BurstParticle> burstParticles = new ArrayList<>();
    private final List<FloatingText> floatingTexts = new ArrayList<>();

    private ActiveAnimation activeAnim = null;
    private double enemyDelayTimer = 0;
    private double time = 0;
    private double shakeStrength = 0;
    private String lastEventMessage = "";
    private double lastEventTimer = 0;
    private long lastTickNanos = System.nanoTime();

    private static final ActionType[] CARD_TYPES = {
            ActionType.SINGLE_ATTACK, ActionType.TEAM_ATTACK,
            ActionType.SHARP_WEAPON, ActionType.SHIELD
    };
    private static final String[] CARD_TITLES = {"Strike", "Storm", "Sword", "Shield"};

    private final Timer loopTimer;

    public ArenaCanvas() {
        setBackground(new Color(14, 18, 28));
        setFocusable(true);

        // Initialize a preview match for the animated backdrop behind the Start screen.
        this.engine = new BattleEngine(playerFaction);
        syncDisplayedStatsImmediately();
        seedAmbientParticles();

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                updateHover(e.getX(), e.getY());
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1) {
                    handleClick(e.getX(), e.getY());
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE && screenMode == ScreenMode.BATTLE) {
                    if (inputPhase == InputPhase.CHOOSE_TARGET) {
                        inputPhase = InputPhase.CHOOSE_POWER;
                    } else if (inputPhase == InputPhase.CHOOSE_POWER) {
                        selectedHeroIndex = -1;
                        inputPhase = InputPhase.CHOOSE_HERO;
                    }
                }
            }
        });

        loopTimer = new Timer(16, e -> tick());
        loopTimer.start();
    }

    private void startMatch(Faction faction) {
        this.playerFaction = faction;
        this.engine = new BattleEngine(faction);
        this.screenMode = ScreenMode.BATTLE;
        this.selectedHeroIndex = -1;
        this.activeAnim = null;
        this.enemyDelayTimer = 0;
        this.burstParticles.clear();
        this.floatingTexts.clear();
        this.lastEventMessage = "";
        this.lastEventTimer = 0;
        syncDisplayedStatsImmediately();
        this.inputPhase = engine.isPlayerTurn() ? InputPhase.CHOOSE_HERO : InputPhase.ENEMY_TURN;
        requestFocusInWindow();
    }

    private void syncDisplayedStatsImmediately() {
        for (int i = 0; i < 2; i++) {
            displayedPlayerHp[i] = engine.getPlayerTeam().getMember(i).getHp();
            displayedEnemyHp[i] = engine.getComputerTeam().getMember(i).getHp();
            playerHitFlash[i] = 0;
            enemyHitFlash[i] = 0;
            playerDeathFade[i] = 1f;
            enemyDeathFade[i] = 1f;
        }
    }

    private void seedAmbientParticles() {
        ambientParticles.clear();
        for (int i = 0; i < 70; i++) {
            AmbientParticle p = new AmbientParticle();
            resetAmbientParticle(p, true);
            ambientParticles.add(p);
        }
    }

    private void resetAmbientParticle(AmbientParticle p, boolean randomY) {
        boolean onLeft = random.nextBoolean();
        Faction sideFaction = onLeft ? playerFaction : playerFaction.opposite();
        FactionTheme theme = ThemeColors.themeOf(sideFaction);
        double minX = onLeft ? 0.0 : 0.46;
        double maxX = onLeft ? 0.54 : 1.0;
        p.x = minX + random.nextDouble() * (maxX - minX);
        p.color = ThemeColors.toColor(theme.ambientParticle());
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
    }

    private void tick() {
        long now = System.nanoTime();
        double dt = Math.min(0.05, Math.max(0.001, (now - lastTickNanos) / 1_000_000_000.0));
        lastTickNanos = now;
        time += dt;

        // Ambient weather particles.
        for (AmbientParticle p : ambientParticles) {
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            if (p.y < -0.06 || p.y > 1.06 || p.x < -0.05 || p.x > 1.05) {
                resetAmbientParticle(p, false);
            }
        }

        // Hit-flashes, smooth HP bars, and defeat fades.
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

        // Burst particles.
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

        // Floating damage/buff numbers.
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

        // Action animation progression and unconditional state-machine safety guards.
        if (activeAnim != null) {
            activeAnim.elapsed += dt;
            if (!activeAnim.impactTriggered && activeAnim.elapsed >= activeAnim.duration * 0.42) {
                activeAnim.impactTriggered = true;
                triggerAnimationImpact(activeAnim);
            }
            if (activeAnim.elapsed >= activeAnim.duration) {
                activeAnim = null;
                afterActionAnimationFinished();
            }
        } else if (screenMode == ScreenMode.BATTLE) {
            if (engine.isGameOver()) {
                screenMode = ScreenMode.GAME_OVER;
            } else if (inputPhase == InputPhase.ENEMY_TURN) {
                enemyDelayTimer -= dt;
                if (enemyDelayTimer <= 0) {
                    if (engine.isPlayerTurn()) {
                        inputPhase = InputPhase.CHOOSE_HERO;
                    } else if (!engine.getLegalActions().isEmpty()) {
                        GameAction aiAction = computerAI.chooseAction(engine);
                        executeAnimatedAction(aiAction, false);
                    } else if (engine.isGameOver()) {
                        screenMode = ScreenMode.GAME_OVER;
                    }
                }
            } else if (!engine.isPlayerTurn()) {
                // Recover if engine turn switched unexpectedly while in a player input phase.
                selectedHeroIndex = -1;
                inputPhase = InputPhase.ENEMY_TURN;
                enemyDelayTimer = 0.45;
            } else if (inputPhase == InputPhase.ANIMATING) {
                inputPhase = InputPhase.CHOOSE_HERO;
            }
        }

        repaint();
    }

    private void executeAnimatedAction(GameAction action, boolean isPlayerActor) {
        Team actorTeam = isPlayerActor ? engine.getPlayerTeam() : engine.getComputerTeam();
        Hero actor = actorTeam.getMember(action.actorIndex());

        ActiveAnimation anim = new ActiveAnimation();
        anim.isPlayerActor = isPlayerActor;
        anim.actorIndex = action.actorIndex();
        anim.type = action.type();
        anim.targetIndex = action.targetIndex();
        anim.faction = actor.getFaction();
        anim.duration = (action.type() == ActionType.TEAM_ATTACK) ? 0.95 : 0.78;
        anim.enemyPrevHp = new int[]{
                engine.getComputerTeam().getMember(0).getHp(),
                engine.getComputerTeam().getMember(1).getHp()
        };
        anim.playerPrevHp = new int[]{
                engine.getPlayerTeam().getMember(0).getHp(),
                engine.getPlayerTeam().getMember(1).getHp()
        };
        anim.enemyPrevState = new String[]{
                engine.getComputerTeam().getMember(0).getStateName(),
                engine.getComputerTeam().getMember(1).getStateName()
        };
        anim.playerPrevState = new String[]{
                engine.getPlayerTeam().getMember(0).getStateName(),
                engine.getPlayerTeam().getMember(1).getStateName()
        };

        String actorName = actor.getName();
        String targetName = (action.type() == ActionType.SINGLE_ATTACK)
                ? (isPlayerActor ? engine.getComputerTeam() : engine.getPlayerTeam())
                .getMember(action.targetIndex()).getName()
                : "";

        boolean wasPlayerTurn = engine.isPlayerTurn();
        int turnBefore = engine.getTurnNumber();

        engine.executeAction(action);

        // Compute one short, clear sentence describing what just happened.
        anim.pendingEventMessage = buildShortMessage(
                actorName, targetName, action, anim.faction,
                isPlayerActor, anim.enemyPrevHp, anim.playerPrevHp,
                anim.enemyPrevState, anim.playerPrevState, wasPlayerTurn, turnBefore
        );

        this.activeAnim = anim;
        this.inputPhase = InputPhase.ANIMATING;
        this.selectedHeroIndex = -1;
    }

    private String buildShortMessage(String actorName, String targetName, GameAction action,
                                     Faction faction, boolean isPlayerActor,
                                     int[] prevEnemyHp, int[] prevPlayerHp,
                                     String[] prevEnemyState, String[] prevPlayerState,
                                     boolean wasPlayerTurn, int turnBefore) {
        Team targetTeam = isPlayerActor ? engine.getComputerTeam() : engine.getPlayerTeam();
        int[] prevHp = isPlayerActor ? prevEnemyHp : prevPlayerHp;
        String[] prevState = isPlayerActor ? prevEnemyState : prevPlayerState;

        switch (action.type()) {
            case SINGLE_ATTACK: {
                Hero target = targetTeam.getMember(action.targetIndex());
                int dmg = Math.max(0, prevHp[action.targetIndex()] - target.getHp());
                if (!target.isAlive()) {
                    return actorName + " defeated " + targetName + "!";
                }
                String newState = target.getStateName();
                if (!newState.equals(prevState[action.targetIndex()])) {
                    return actorName + " hit " + targetName + " for " + dmg + " — " + newState + "!";
                }
                return actorName + " hit " + targetName + " for " + dmg + "!";
            }
            case TEAM_ATTACK: {
                int total = 0;
                for (int i = 0; i < 2; i++) {
                    total += Math.max(0, prevHp[i] - targetTeam.getMember(i).getHp());
                }
                return actorName + " unleashed Storm (" + total + " total damage)!";
            }
            case SHARP_WEAPON:
                return actorName + " sharpened its blade (+8 ATK)!";
            case SHIELD:
                return actorName + " raised a Shield (-8 DMG)!";
            default:
                return "";
        }
    }

    private void triggerAnimationImpact(ActiveAnimation anim) {
        int w = getWidth();
        int h = getHeight();
        double scale = computeScale(w, h);
        Color elemColor = ThemeColors.toColor(ThemeColors.themeOf(anim.faction).accent());

        showEvent(anim.pendingEventMessage);

        Team targetTeam = anim.isPlayerActor ? engine.getComputerTeam() : engine.getPlayerTeam();
        int[] prevHp = anim.isPlayerActor ? anim.enemyPrevHp : anim.playerPrevHp;
        float[] targetFlash = anim.isPlayerActor ? enemyHitFlash : playerHitFlash;

        if (anim.type == ActionType.SINGLE_ATTACK) {
            Point2D.Double pos = getHeroCenter(w, h, !anim.isPlayerActor, anim.targetIndex);
            int dmg = Math.max(0, prevHp[anim.targetIndex] - targetTeam.getMember(anim.targetIndex).getHp());
            targetFlash[anim.targetIndex] = 1f;
            shakeStrength = Math.max(shakeStrength, 10 * scale);
            spawnBurst(pos.x, pos.y - 70 * scale, elemColor, 26, scale);
            spawnFloatingText(dmg > 0 ? "-" + dmg : "BLOCKED",
                    pos.x, pos.y - 165 * scale, dmg > 0 ? Color.WHITE : new Color(160, 238, 255),
                    (int) (30 * scale));
        } else if (anim.type == ActionType.TEAM_ATTACK) {
            shakeStrength = Math.max(shakeStrength, 14 * scale);
            for (int i = 0; i < 2; i++) {
                int dmg = prevHp[i] - targetTeam.getMember(i).getHp();
                if (prevHp[i] > 0) {
                    Point2D.Double pos = getHeroCenter(w, h, !anim.isPlayerActor, i);
                    targetFlash[i] = 1f;
                    spawnBurst(pos.x, pos.y - 70 * scale, elemColor, 22, scale);
                    spawnFloatingText(dmg > 0 ? "-" + dmg : "BLOCKED",
                            pos.x, pos.y - 165 * scale, dmg > 0 ? elemColor.brighter() : new Color(160, 238, 255),
                            (int) (28 * scale));
                }
            }
        } else if (anim.type == ActionType.SHARP_WEAPON) {
            Point2D.Double pos = getHeroCenter(w, h, anim.isPlayerActor, anim.actorIndex);
            spawnBurst(pos.x, pos.y - 90 * scale, new Color(255, 224, 96), 20, scale);
            spawnFloatingText("+8 ATK", pos.x, pos.y - 175 * scale, new Color(255, 228, 108), (int) (28 * scale));
        } else if (anim.type == ActionType.SHIELD) {
            Point2D.Double pos = getHeroCenter(w, h, anim.isPlayerActor, anim.actorIndex);
            spawnBurst(pos.x, pos.y - 80 * scale, new Color(102, 228, 255), 20, scale);
            spawnFloatingText("SHIELD!", pos.x, pos.y - 175 * scale, new Color(148, 240, 255), (int) (28 * scale));
        }
    }

    private void afterActionAnimationFinished() {
        if (engine.isGameOver()) {
            screenMode = ScreenMode.GAME_OVER;
            return;
        }
        // Check if a turn was skipped and surface that clearly in the short message.
        List<String> log = engine.getBattleLog();
        if (!log.isEmpty()) {
            String tail = log.get(log.size() - 1);
            if (tail.contains("burn damage")) {
                showEvent(tail);
            }
            for (int i = Math.max(0, log.size() - 5); i < log.size(); i++) {
                if (log.get(i).contains("turn skipped")) {
                    showEvent("Turn skipped — all heroes were frozen!");
                    break;
                }
            }
        }

        if (engine.isPlayerTurn()) {
            inputPhase = InputPhase.CHOOSE_HERO;
        } else {
            inputPhase = InputPhase.ENEMY_TURN;
            enemyDelayTimer = 0.55;
        }
    }

    private void showEvent(String message) {
        if (message != null && !message.isEmpty()) {
            this.lastEventMessage = message;
            this.lastEventTimer = 4.2;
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
        ft.maxLife = 1.05;
        ft.color = color;
        ft.fontSize = Math.max(18, fontSize);
        floatingTexts.add(ft);
    }

    private void updateHover(int mx, int my) {
        hoveredPlayerHero = -1;
        hoveredEnemyHero = -1;
        hoveredCardIndex = -1;
        hoveredButtonId = -1;

        if (screenMode == ScreenMode.START) {
            if (startIceBtn.contains(mx, my)) hoveredButtonId = 1;
            else if (startFireBtn.contains(mx, my)) hoveredButtonId = 2;
            setCursor(Cursor.getPredefinedCursor(hoveredButtonId > 0 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            return;
        }

        if (screenMode == ScreenMode.GAME_OVER) {
            if (playAgainBtn.contains(mx, my)) hoveredButtonId = 3;
            else if (switchFactionBtn.contains(mx, my)) hoveredButtonId = 4;
            setCursor(Cursor.getPredefinedCursor(hoveredButtonId > 0 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            return;
        }

        if (restartCornerBtn.contains(mx, my)) {
            hoveredButtonId = 5;
        }

        if (inputPhase == InputPhase.CHOOSE_HERO || inputPhase == InputPhase.CHOOSE_POWER) {
            for (int i = 0; i < 2; i++) {
                Hero h = engine.getPlayerTeam().getMember(i);
                if (h.isAlive() && h.canAct() && playerHitboxes[i] != null && playerHitboxes[i].contains(mx, my)) {
                    hoveredPlayerHero = i;
                }
            }
        }
        if (inputPhase == InputPhase.CHOOSE_POWER) {
            for (int i = 0; i < 4; i++) {
                if (cardHitboxes[i] != null && cardHitboxes[i].contains(mx, my)
                        && engine.isActionAllowed(selectedHeroIndex, CARD_TYPES[i])) {
                    hoveredCardIndex = i;
                }
            }
        }
        if (inputPhase == InputPhase.CHOOSE_TARGET) {
            for (int i = 0; i < 2; i++) {
                Hero e = engine.getComputerTeam().getMember(i);
                if (e.isAlive() && enemyHitboxes[i] != null && enemyHitboxes[i].contains(mx, my)) {
                    hoveredEnemyHero = i;
                }
            }
        }

        boolean hand = hoveredButtonId > 0 || hoveredPlayerHero >= 0 || hoveredEnemyHero >= 0 || hoveredCardIndex >= 0;
        setCursor(Cursor.getPredefinedCursor(hand ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
    }

    private void handleClick(int mx, int my) {
        if (screenMode == ScreenMode.START) {
            if (startIceBtn.contains(mx, my)) {
                startMatch(Faction.ICE);
            } else if (startFireBtn.contains(mx, my)) {
                startMatch(Faction.FIRE);
            }
            return;
        }

        if (screenMode == ScreenMode.GAME_OVER) {
            if (playAgainBtn.contains(mx, my)) {
                startMatch(playerFaction);
            } else if (switchFactionBtn.contains(mx, my)) {
                screenMode = ScreenMode.START;
            }
            return;
        }

        if (restartCornerBtn.contains(mx, my)) {
            screenMode = ScreenMode.START;
            activeAnim = null;
            selectedHeroIndex = -1;
            inputPhase = InputPhase.CHOOSE_HERO;
            return;
        }

        if (inputPhase == InputPhase.CHOOSE_HERO) {
            for (int i = 0; i < 2; i++) {
                Hero h = engine.getPlayerTeam().getMember(i);
                if (h.isAlive() && h.canAct() && playerHitboxes[i] != null && playerHitboxes[i].contains(mx, my)) {
                    selectedHeroIndex = i;
                    inputPhase = InputPhase.CHOOSE_POWER;
                    return;
                }
            }
        } else if (inputPhase == InputPhase.CHOOSE_POWER) {
            // Check action cards first.
            for (int i = 0; i < 4; i++) {
                if (cardHitboxes[i] != null && cardHitboxes[i].contains(mx, my)
                        && engine.isActionAllowed(selectedHeroIndex, CARD_TYPES[i])) {
                    ActionType chosen = CARD_TYPES[i];
                    if (chosen == ActionType.SINGLE_ATTACK) {
                        inputPhase = InputPhase.CHOOSE_TARGET;
                    } else {
                        executeAnimatedAction(new GameAction(selectedHeroIndex, chosen, -1), true);
                    }
                    return;
                }
            }
            // Allow switching to the other ready hero directly by clicking them.
            for (int i = 0; i < 2; i++) {
                Hero h = engine.getPlayerTeam().getMember(i);
                if (h.isAlive() && h.canAct() && playerHitboxes[i] != null && playerHitboxes[i].contains(mx, my)) {
                    selectedHeroIndex = i;
                    return;
                }
            }
            // Clicking empty battlefield deselects back to "Choose your hero".
            selectedHeroIndex = -1;
            inputPhase = InputPhase.CHOOSE_HERO;
        } else if (inputPhase == InputPhase.CHOOSE_TARGET) {
            for (int i = 0; i < 2; i++) {
                Hero e = engine.getComputerTeam().getMember(i);
                if (e.isAlive() && enemyHitboxes[i] != null && enemyHitboxes[i].contains(mx, my)) {
                    executeAnimatedAction(GameAction.singleAttack(selectedHeroIndex, i), true);
                    return;
                }
            }
            // Clicking outside enemies cancels back to action cards.
            inputPhase = InputPhase.CHOOSE_POWER;
        }
    }

    private double computeScale(int w, int h) {
        return Math.max(0.68, Math.min(1.38, Math.min(w / 1280.0, h / 720.0)));
    }

    private Point2D.Double getHeroCenter(int w, int h, boolean isPlayerSide, int index) {
        double groundY = h * 0.72;
        double frontFootY = groundY + h * 0.055;
        double backFootY = groundY - h * 0.015;
        if (isPlayerSide) {
            double x = (index == 0) ? w * 0.27 : w * 0.14;
            double y = (index == 0) ? frontFootY : backFootY;
            return new Point2D.Double(x, y);
        } else {
            double x = (index == 0) ? w * 0.73 : w * 0.86;
            double y = (index == 0) ? frontFootY : backFootY;
            return new Point2D.Double(x, y);
        }
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }

        Graphics2D worldG = (Graphics2D) g0.create();
        worldG.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        worldG.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        double scale = computeScale(w, h);

        // Apply subtle camera shake strictly to the battlefield world, never to HUD buttons.
        if (shakeStrength > 0.2) {
            double sx = (random.nextDouble() - 0.5) * shakeStrength;
            double sy = (random.nextDouble() - 0.5) * shakeStrength;
            worldG.translate(sx, sy);
        }

        drawBackground(worldG, w, h);
        drawGround(worldG, w, h);
        drawAmbientParticles(worldG, w, h);
        if (screenMode != ScreenMode.START) {
            drawHeroes(worldG, w, h, scale);
        }
        drawActiveEffects(worldG, w, h, scale);
        drawBurstParticles(worldG);
        drawFloatingTexts(worldG);
        worldG.dispose();

        Graphics2D hudG = (Graphics2D) g0.create();
        hudG.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        hudG.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        if (screenMode == ScreenMode.BATTLE) {
            drawRestartCornerButton(hudG, w, scale);
            drawBannerAndEvent(hudG, w, scale);
            if (inputPhase == InputPhase.CHOOSE_POWER && selectedHeroIndex >= 0) {
                drawActionCards(hudG, w, h, scale);
            }
        } else if (screenMode == ScreenMode.START) {
            drawStartOverlay(hudG, w, h, scale);
        } else if (screenMode == ScreenMode.GAME_OVER) {
            drawGameOverOverlay(hudG, w, h, scale);
        }

        hudG.dispose();
    }

    private void drawBackground(Graphics2D g, int w, int h) {
        FactionTheme leftTheme = ThemeColors.themeOf(playerFaction);
        FactionTheme rightTheme = ThemeColors.themeOf(playerFaction.opposite());
        Color leftSkyTop = ThemeColors.toColor(leftTheme.skyTop());
        Color rightSkyTop = ThemeColors.toColor(rightTheme.skyTop());
        Color leftHorizon = ThemeColors.toColor(leftTheme.horizon());
        Color rightHorizon = ThemeColors.toColor(rightTheme.horizon());

        // Upper split sky gradient.
        g.setPaint(new GradientPaint(0, 0, leftSkyTop, w, 0, rightSkyTop));
        g.fillRect(0, 0, w, (int) (h * 0.72));

        // Warm/cool atmospheric glow along the horizon.
        g.setPaint(new GradientPaint(0, (int) (h * 0.68), new Color(leftHorizon.getRed(), leftHorizon.getGreen(), leftHorizon.getBlue(), 165),
                w / 2f, (int) (h * 0.25), new Color(0, 0, 0, 0)));
        g.fillRect(0, 0, w / 2 + 80, (int) (h * 0.72));

        g.setPaint(new GradientPaint(w, (int) (h * 0.68), new Color(rightHorizon.getRed(), rightHorizon.getGreen(), rightHorizon.getBlue(), 165),
                w / 2f, (int) (h * 0.25), new Color(0, 0, 0, 0)));
        g.fillRect(w / 2 - 80, 0, w / 2 + 80, (int) (h * 0.72));

        // Central elemental clash glow.
        g.setPaint(new RadialGradientPaint(new Point2D.Double(w / 2.0, h * 0.62), (float) (w * 0.26),
                new float[]{0f, 1f}, new Color[]{new Color(255, 228, 178, 95), new Color(255, 228, 178, 0)}));
        g.fillRect(0, (int) (h * 0.2), w, (int) (h * 0.55));

        // Distant mountain silhouettes.
        int baseY = (int) (h * 0.66);
        Polygon farLeft = new Polygon(
                new int[]{0, 0, (int) (w * 0.14), (int) (w * 0.26), (int) (w * 0.40), (int) (w * 0.52), (int) (w * 0.56)},
                new int[]{baseY, (int) (h * 0.36), (int) (h * 0.24), (int) (h * 0.42), (int) (h * 0.31), (int) (h * 0.54), baseY},
                7);
        g.setColor(ThemeColors.toColor(leftTheme.mountain(), 220));
        g.fillPolygon(farLeft);

        Polygon farRight = new Polygon(
                new int[]{w, w, (int) (w * 0.86), (int) (w * 0.74), (int) (w * 0.60), (int) (w * 0.48), (int) (w * 0.44)},
                new int[]{baseY, (int) (h * 0.36), (int) (h * 0.24), (int) (h * 0.42), (int) (h * 0.31), (int) (h * 0.54), baseY},
                7);
        g.setColor(ThemeColors.toColor(rightTheme.mountain(), 220));
        g.fillPolygon(farRight);
    }

    private void drawGround(Graphics2D g, int w, int h) {
        int horizonY = (int) (h * 0.65);
        Color leftGround = ThemeColors.toColor(ThemeColors.themeOf(playerFaction).ground());
        Color rightGround = ThemeColors.toColor(ThemeColors.themeOf(playerFaction.opposite()).ground());

        g.setPaint(new GradientPaint(0, horizonY, leftGround, w, horizonY, rightGround));
        g.fillRect(0, horizonY, w, h - horizonY);

        // Darker depth gradient toward bottom of screen.
        g.setPaint(new GradientPaint(0, horizonY, new Color(0, 0, 0, 0), 0, h, new Color(10, 12, 20, 200)));
        g.fillRect(0, horizonY, w, h - horizonY);

        // Crisp arena horizon rim.
        g.setColor(new Color(255, 240, 220, 75));
        g.setStroke(new BasicStroke(2f));
        g.drawLine(0, horizonY, w, horizonY);

        // Central elemental arena ring on the ground.
        double ringW = w * 0.30;
        double ringH = h * 0.14;
        g.setColor(new Color(255, 255, 255, 42));
        g.setStroke(new BasicStroke(2.5f));
        g.draw(new Ellipse2D.Double(w / 2.0 - ringW / 2, h * 0.72 - ringH / 2, ringW, ringH));
        g.setColor(new Color(255, 255, 255, 24));
        g.draw(new Ellipse2D.Double(w / 2.0 - ringW * 0.36, h * 0.72 - ringH * 0.36, ringW * 0.72, ringH * 0.72));
    }

    private void drawAmbientParticles(Graphics2D g, int w, int h) {
        for (AmbientParticle p : ambientParticles) {
            int alpha = (int) (p.alpha * 255);
            g.setColor(new Color(p.color.getRed(), p.color.getGreen(), p.color.getBlue(), alpha));
            g.fill(new Ellipse2D.Double(p.x * w, p.y * h, p.size, p.size));
        }
    }

    private void drawHeroes(Graphics2D g, int w, int h, double scale) {
        Team pt = engine.getPlayerTeam();
        Team et = engine.getComputerTeam();

        // Draw back-row hero (Mage, index 1) before front-row (Warrior, index 0) for natural depth.
        int[] order = {1, 0};
        for (int i : order) {
            drawSingleHeroSlot(g, w, h, scale, true, i, pt.getMember(i));
            drawSingleHeroSlot(g, w, h, scale, false, i, et.getMember(i));
        }
    }

    private void drawSingleHeroSlot(Graphics2D g, int w, int h, double scale,
                                    boolean isPlayerSide, int index, Hero hero) {
        Point2D.Double base = getHeroCenter(w, h, isPlayerSide, index);
        double drawX = base.x;
        double drawY = base.y;

        // Lunge animation when this hero performs Strike or rises slightly on Storm.
        if (activeAnim != null && activeAnim.isPlayerActor == isPlayerSide && activeAnim.actorIndex == index) {
            double progress = activeAnim.elapsed / activeAnim.duration;
            if (activeAnim.type == ActionType.SINGLE_ATTACK) {
                Point2D.Double target = getHeroCenter(w, h, !isPlayerSide, activeAnim.targetIndex);
                double lunge = Math.sin(Math.min(1.0, progress) * Math.PI);
                drawX += (target.x - base.x) * lunge * 0.56;
                drawY += (target.y - base.y) * lunge * 0.56;
            } else if (activeAnim.type == ActionType.TEAM_ATTACK) {
                double lift = Math.sin(Math.min(1.0, progress) * Math.PI);
                drawY -= 32 * scale * lift;
            }
        }

        boolean hovered = screenMode == ScreenMode.BATTLE && (isPlayerSide
                ? hoveredPlayerHero == index
                : hoveredEnemyHero == index);
        boolean selected = screenMode == ScreenMode.BATTLE && isPlayerSide && selectedHeroIndex == index;
        boolean isTarget = screenMode == ScreenMode.BATTLE && !isPlayerSide
                && inputPhase == InputPhase.CHOOSE_TARGET && hero.isAlive();

        double displayedHp = isPlayerSide ? displayedPlayerHp[index] : displayedEnemyHp[index];
        float hitFlash = isPlayerSide ? playerHitFlash[index] : enemyHitFlash[index];
        float deathFade = isPlayerSide ? playerDeathFade[index] : enemyDeathFade[index];

        HeroRenderer.drawHero(g, hero, drawX, drawY, scale * 1.15, isPlayerSide,
                time, hovered, selected, isTarget, hitFlash, deathFade);

        // Save click hitbox covering the hero silhouette AND its overhead name/HP bar.
        RoundRectangle2D box = new RoundRectangle2D.Double(
                base.x - 86 * scale, base.y - 315 * scale, 172 * scale, 335 * scale, 24, 24);
        if (isPlayerSide) {
            playerHitboxes[index] = box;
        } else {
            enemyHitboxes[index] = box;
        }

        // Overhead HUD: ONLY name, health bar, and status icon.
        double hudTop = (hero.isAlive() ? drawY - 305 * scale : drawY - 120 * scale);
        HeroRenderer.drawOverheadHud(g, hero, drawX, hudTop, scale, displayedHp, time);
    }

    private void drawActiveEffects(Graphics2D g, int w, int h, double scale) {
        if (activeAnim == null) {
            return;
        }
        double p = activeAnim.elapsed / activeAnim.duration;
        Color elem = ThemeColors.toColor(ThemeColors.themeOf(activeAnim.faction).accent());

        if (activeAnim.type == ActionType.TEAM_ATTACK) {
            // Sweeping elemental storm wave across the enemy half of the battlefield.
            double startX = activeAnim.isPlayerActor ? w * 0.25 : w * 0.75;
            double endX = activeAnim.isPlayerActor ? w * 0.88 : w * 0.12;
            double wx = startX + (endX - startX) * p;
            double alpha = Math.sin(p * Math.PI);
            g.setPaint(new RadialGradientPaint(new Point2D.Double(wx, h * 0.56), (float) (200 * scale),
                    new float[]{0f, 1f},
                    new Color[]{new Color(elem.getRed(), elem.getGreen(), elem.getBlue(), (int) (180 * alpha)),
                            new Color(elem.getRed(), elem.getGreen(), elem.getBlue(), 0)}));
            g.fill(new Ellipse2D.Double(wx - 200 * scale, h * 0.56 - 140 * scale, 400 * scale, 280 * scale));
        } else if (activeAnim.type == ActionType.SHIELD) {
            Point2D.Double pos = getHeroCenter(w, h, activeAnim.isPlayerActor, activeAnim.actorIndex);
            double r = (55 + p * 120) * scale;
            g.setColor(new Color(120, 232, 255, (int) (220 * (1 - p))));
            g.setStroke(new BasicStroke((float) (6 * scale)));
            g.draw(new Ellipse2D.Double(pos.x - r, pos.y - 95 * scale - r, r * 2, r * 2));
        } else if (activeAnim.type == ActionType.SHARP_WEAPON) {
            Point2D.Double pos = getHeroCenter(w, h, activeAnim.isPlayerActor, activeAnim.actorIndex);
            double r = (45 + p * 110) * scale;
            g.setColor(new Color(255, 224, 102, (int) (220 * (1 - p))));
            g.setStroke(new BasicStroke((float) (5 * scale)));
            g.draw(new Ellipse2D.Double(pos.x - r, pos.y - 95 * scale - r, r * 2, r * 2));
        }
    }

    private void drawBurstParticles(Graphics2D g) {
        for (BurstParticle p : burstParticles) {
            float alpha = Math.max(0f, (float) (1.0 - p.life / p.maxLife));
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            g.setColor(p.color);
            g.fill(new Ellipse2D.Double(p.x - p.size / 2, p.y - p.size / 2, p.size, p.size));
        }
        g.setComposite(AlphaComposite.SrcOver);
    }

    private void drawFloatingTexts(Graphics2D g) {
        for (FloatingText ft : floatingTexts) {
            float alpha = Math.max(0f, (float) (1.0 - ft.life / ft.maxLife));
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            g.setFont(new Font("SansSerif", Font.BOLD, ft.fontSize));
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

    private void drawBannerAndEvent(Graphics2D g, int w, double scale) {
        String bannerText;
        Color accent;
        switch (inputPhase) {
            case CHOOSE_HERO:
                bannerText = "Choose your hero";
                accent = new Color(255, 214, 102);
                break;
            case CHOOSE_POWER:
                bannerText = "Choose a power";
                accent = ThemeColors.toColor(ThemeColors.themeOf(playerFaction).accent());
                break;
            case CHOOSE_TARGET:
                bannerText = "Choose your target";
                accent = new Color(255, 96, 82);
                break;
            case ENEMY_TURN:
                bannerText = "Enemy turn";
                accent = new Color(196, 128, 255);
                break;
            default:
                bannerText = engine.isPlayerTurn() ? "Your turn" : "Enemy turn";
                accent = new Color(235, 240, 250);
                break;
        }

        double margin = Math.max(14, 22 * scale);
        double maxBannerW = Math.max(220, w - (restartCornerBtn.getWidth() + margin * 2.5) * 2);
        double bannerW = Math.min(420 * scale, maxBannerW);
        double bannerH = 54 * scale;
        double bx = (w - bannerW) / 2;
        double by = Math.max(12, 20 * scale);

        g.setColor(new Color(14, 18, 28, 215));
        g.fill(new RoundRectangle2D.Double(bx, by, bannerW, bannerH, 28 * scale, 28 * scale));
        g.setColor(accent);
        g.setStroke(new BasicStroke((float) (3.0 * scale)));
        g.draw(new RoundRectangle2D.Double(bx, by, bannerW, bannerH, 28 * scale, 28 * scale));

        g.setFont(new Font("SansSerif", Font.BOLD, Math.max(18, (int) (26 * scale))));
        FontMetrics fm = g.getFontMetrics();
        int tx = (int) (w / 2.0 - fm.stringWidth(bannerText) / 2.0);
        int ty = (int) (by + (bannerH + fm.getAscent() - fm.getDescent()) / 2.0);
        g.setColor(Color.WHITE);
        g.drawString(bannerText, tx, ty);

        // Single short message about what just happened.
        if (!lastEventMessage.isEmpty() && lastEventTimer > 0) {
            float alpha = (float) Math.min(1.0, lastEventTimer * 0.9);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            g.setFont(new Font("SansSerif", Font.BOLD, Math.max(13, (int) (16 * scale))));
            FontMetrics efm = g.getFontMetrics();
            double mw = efm.stringWidth(lastEventMessage) + 34 * scale;
            double mh = 34 * scale;
            double mx = (w - mw) / 2;
            double my = by + bannerH + 10 * scale;
            g.setColor(new Color(12, 16, 24, 195));
            g.fill(new RoundRectangle2D.Double(mx, my, mw, mh, 18 * scale, 18 * scale));
            g.setColor(new Color(255, 242, 200));
            g.drawString(lastEventMessage,
                    (int) (mx + (mw - efm.stringWidth(lastEventMessage)) / 2.0),
                    (int) (my + (mh + efm.getAscent() - efm.getDescent()) / 2.0));
            g.setComposite(AlphaComposite.SrcOver);
        }
    }

    private void drawActionCards(Graphics2D g, int w, int h, double scale) {
        Hero hero = engine.getPlayerTeam().getMember(selectedHeroIndex);
        FactionTheme theme = ThemeColors.themeOf(hero.getFaction());

        int stormCd = hero.getTeamAttackCooldown();
        String[] descriptions = {
                theme.strikeDescription(),
                "Half hit to all",
                "+8 attack power",
                "-8 damage taken"
        };

        double margin = Math.max(14, 20 * scale);
        double gap = Math.max(10, 16 * scale);
        double maxCardW = (w - margin * 2 - gap * 3) / 4.0;
        double cardW = Math.min(204 * scale, maxCardW);
        double cardH = Math.max(96, 114 * scale);
        double totalW = cardW * 4 + gap * 3;
        double startX = Math.max(margin, (w - totalW) / 2);
        double baseY = Math.max(margin, h - cardH - Math.max(14, 24 * scale));

        for (int i = 0; i < 4; i++) {
            boolean allowed = engine.isActionAllowed(selectedHeroIndex, CARD_TYPES[i]);
            boolean hovered = hoveredCardIndex == i && allowed;
            double cx = startX + i * (cardW + gap);
            double cy = baseY - (hovered ? 10 * scale : 0);

            cardHitboxes[i] = new RoundRectangle2D.Double(cx, cy, cardW, cardH, 18 * scale, 18 * scale);

            g.setColor(allowed
                    ? (hovered ? new Color(46, 56, 78, 248) : new Color(26, 32, 46, 232))
                    : new Color(24, 26, 34, 175));
            g.fill(cardHitboxes[i]);

            Color border = allowed
                    ? (hovered ? new Color(255, 224, 118) : ThemeColors.toColor(theme.cardBorder()))
                    : new Color(84, 90, 104);
            g.setColor(border);
            g.setStroke(new BasicStroke((float) ((hovered ? 3.5 : 2.2) * scale)));
            g.draw(cardHitboxes[i]);

            // Icon on the left half of the card.
            if (!allowed) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
            }
            HeroRenderer.drawActionIcon(g, CARD_TYPES[i], hero.getFaction(),
                    cx + 42 * scale, cy + cardH / 2, 26 * scale, time);

            // Title + one-line explanation.
            g.setColor(allowed ? Color.WHITE : new Color(150, 156, 168));
            g.setFont(new Font("SansSerif", Font.BOLD, Math.max(14, (int) (18 * scale))));
            g.drawString(CARD_TITLES[i], (int) (cx + 76 * scale), (int) (cy + 48 * scale));

            g.setColor(allowed ? new Color(210, 220, 236) : new Color(130, 136, 148));
            g.setFont(new Font("SansSerif", Font.PLAIN, Math.max(11, (int) (12.5 * scale))));
            g.drawString(descriptions[i], (int) (cx + 76 * scale), (int) (cy + 74 * scale));

            g.setComposite(AlphaComposite.SrcOver);

            if (!allowed) {
                String stamp = (CARD_TYPES[i] == ActionType.TEAM_ATTACK)
                        ? ("READY IN " + stormCd + " TURN" + (stormCd == 1 ? "" : "S"))
                        : "EQUIPPED";
                g.setFont(new Font("SansSerif", Font.BOLD, Math.max(10, (int) (11 * scale))));
                g.setColor(new Color(255, 200, 112, 240));
                g.drawString(stamp, (int) (cx + 76 * scale), (int) (cy + 95 * scale));

                if (CARD_TYPES[i] == ActionType.TEAM_ATTACK && stormCd > 0) {
                    double br = 15 * scale;
                    double bcx = cx + cardW - br - 8 * scale;
                    double bcy = cy + br + 8 * scale;
                    g.setColor(new Color(214, 118, 42));
                    g.fill(new Ellipse2D.Double(bcx - br, bcy - br, br * 2, br * 2));
                    g.setColor(Color.WHITE);
                    g.setStroke(new BasicStroke(1.8f));
                    g.draw(new Ellipse2D.Double(bcx - br, bcy - br, br * 2, br * 2));
                    g.setFont(new Font("SansSerif", Font.BOLD, Math.max(12, (int) (15 * scale))));
                    FontMetrics bfm = g.getFontMetrics();
                    String num = String.valueOf(stormCd);
                    g.drawString(num,
                            (int) (bcx - bfm.stringWidth(num) / 2.0),
                            (int) (bcy + (bfm.getAscent() - bfm.getDescent()) / 2.0));
                }
            }
        }
    }

    private void drawRestartCornerButton(Graphics2D g, int w, double scale) {
        double margin = Math.max(16, 24 * scale);
        double bw = Math.max(94, 116 * scale);
        double bh = Math.max(34, 38 * scale);
        double bx = Math.max(margin, w - bw - margin);
        double by = Math.max(14, 22 * scale);
        restartCornerBtn = new RoundRectangle2D.Double(bx, by, bw, bh, 18 * scale, 18 * scale);

        g.setColor(hoveredButtonId == 5 ? new Color(56, 68, 92, 235) : new Color(20, 26, 38, 195));
        g.fill(restartCornerBtn);
        g.setColor(new Color(255, 255, 255, 140));
        g.setStroke(new BasicStroke(1.6f));
        g.draw(restartCornerBtn);

        g.setFont(new Font("SansSerif", Font.BOLD, Math.max(12, (int) (13 * scale))));
        FontMetrics fm = g.getFontMetrics();
        String label = "Restart";
        g.setColor(Color.WHITE);
        g.drawString(label,
                (int) (bx + (bw - fm.stringWidth(label)) / 2.0),
                (int) (by + (bh + fm.getAscent() - fm.getDescent()) / 2.0));
    }

    private void drawStartOverlay(Graphics2D g, int w, int h, double scale) {
        g.setColor(new Color(10, 14, 24, 155));
        g.fillRect(0, 0, w, h);

        // Title.
        g.setFont(new Font("SansSerif", Font.BOLD, Math.max(36, (int) (62 * scale))));
        FontMetrics tfm = g.getFontMetrics();
        String title = "ELEMENTAL ARENA";
        int tx = (int) (w / 2.0 - tfm.stringWidth(title) / 2.0);
        int ty = (int) (h * 0.28);
        g.setColor(new Color(0, 0, 0, 190));
        g.drawString(title, tx + 3, ty + 4);
        g.setColor(new Color(255, 224, 122));
        g.drawString(title, tx, ty);

        // Exactly 3 short lines explaining the goal.
        String[] lines = {
                "Lead 2 elemental heroes against the enemy team.",
                "Fire burns enemies over 2 turns. Ice freezes them for 1 turn.",
                "Defeat both enemy heroes to win the arena."
        };
        g.setFont(new Font("SansSerif", Font.PLAIN, Math.max(15, (int) (21 * scale))));
        FontMetrics lfm = g.getFontMetrics();
        g.setColor(new Color(236, 242, 250));
        for (int i = 0; i < lines.length; i++) {
            int lx = (int) (w / 2.0 - lfm.stringWidth(lines[i]) / 2.0);
            g.drawString(lines[i], lx, (int) (h * 0.38 + i * 34 * scale));
        }

        // Two bold faction choice buttons clamped inside window bounds.
        double margin = Math.max(16, 24 * scale);
        double gap = Math.max(18, 36 * scale);
        double bw = Math.min(250 * scale, (w - margin * 2 - gap) / 2.0);
        double bh = Math.max(58, 74 * scale);
        double by = Math.min(h - bh - margin, h * 0.58);
        startIceBtn = new RoundRectangle2D.Double(w / 2.0 - bw - gap / 2, by, bw, bh, 22 * scale, 22 * scale);
        startFireBtn = new RoundRectangle2D.Double(w / 2.0 + gap / 2, by, bw, bh, 22 * scale, 22 * scale);

        FactionTheme iceTheme = ThemeColors.themeOf(Faction.ICE);
        FactionTheme fireTheme = ThemeColors.themeOf(Faction.FIRE);
        drawBigChoiceButton(g, startIceBtn, iceTheme.startButtonLabel(),
                ThemeColors.toColor(iceTheme.buttonBg()),
                ThemeColors.toColor(iceTheme.buttonBorder()), hoveredButtonId == 1, scale);
        drawBigChoiceButton(g, startFireBtn, fireTheme.startButtonLabel(),
                ThemeColors.toColor(fireTheme.buttonBg()),
                ThemeColors.toColor(fireTheme.buttonBorder()), hoveredButtonId == 2, scale);
    }

    private void drawGameOverOverlay(Graphics2D g, int w, int h, double scale) {
        g.setColor(new Color(8, 12, 22, 182));
        g.fillRect(0, 0, w, h);

        boolean playerWon = engine.getWinner() == engine.getPlayerTeam();
        String title = playerWon ? "VICTORY" : "DEFEAT";
        Color titleColor = playerWon ? new Color(255, 220, 96) : new Color(242, 96, 92);

        g.setFont(new Font("SansSerif", Font.BOLD, Math.max(44, (int) (78 * scale))));
        FontMetrics tfm = g.getFontMetrics();
        int tx = (int) (w / 2.0 - tfm.stringWidth(title) / 2.0);
        int ty = (int) (h * 0.36);
        g.setColor(new Color(0, 0, 0, 200));
        g.drawString(title, tx + 4, ty + 5);
        g.setColor(titleColor);
        g.drawString(title, tx, ty);

        String subtitle = playerWon
                ? "Your " + playerFaction.getDisplayName() + " heroes conquered the arena in " + engine.getTurnNumber() + " turns!"
                : "Your team fell after " + engine.getTurnNumber() + " turns. Ready for a rematch?";
        g.setFont(new Font("SansSerif", Font.PLAIN, Math.max(16, (int) (22 * scale))));
        FontMetrics sfm = g.getFontMetrics();
        g.setColor(new Color(235, 240, 250));
        g.drawString(subtitle, (int) (w / 2.0 - sfm.stringWidth(subtitle) / 2.0), (int) (h * 0.45));

        double margin = Math.max(16, 24 * scale);
        double gap = Math.max(16, 28 * scale);
        double bw = Math.min(230 * scale, (w - margin * 2 - gap) / 2.0);
        double bh = Math.max(54, 66 * scale);
        double by = Math.min(h - bh - margin, h * 0.56);
        playAgainBtn = new RoundRectangle2D.Double(w / 2.0 - bw - gap / 2, by, bw, bh, 20 * scale, 20 * scale);
        switchFactionBtn = new RoundRectangle2D.Double(w / 2.0 + gap / 2, by, bw, bh, 20 * scale, 20 * scale);

        FactionTheme playerTheme = ThemeColors.themeOf(playerFaction);
        drawBigChoiceButton(g, playAgainBtn, "Play Again",
                ThemeColors.toColor(playerTheme.buttonBg()),
                new Color(255, 232, 160), hoveredButtonId == 3, scale);
        drawBigChoiceButton(g, switchFactionBtn, "Switch Faction",
                new Color(58, 68, 88), new Color(210, 220, 236), hoveredButtonId == 4, scale);
    }

    private void drawBigChoiceButton(Graphics2D g, RoundRectangle2D rect, String label,
                                     Color bg, Color border, boolean hovered, double scale) {
        double lift = hovered ? 4 * scale : 0;
        RoundRectangle2D r = new RoundRectangle2D.Double(
                rect.getX(), rect.getY() - lift, rect.getWidth(), rect.getHeight(),
                rect.getArcWidth(), rect.getArcHeight());
        g.setColor(hovered ? bg.brighter() : bg);
        g.fill(r);
        g.setColor(hovered ? Color.WHITE : border);
        g.setStroke(new BasicStroke((float) ((hovered ? 3.5 : 2.2) * scale)));
        g.draw(r);

        g.setFont(new Font("SansSerif", Font.BOLD, Math.max(16, (int) (22 * scale))));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(Color.WHITE);
        g.drawString(label,
                (int) (r.getX() + (r.getWidth() - fm.stringWidth(label)) / 2.0),
                (int) (r.getY() + (r.getHeight() + fm.getAscent() - fm.getDescent()) / 2.0));
    }
}
