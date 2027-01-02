package arena.ui;

import arena.composite.Hero;
import arena.composite.Team;
import arena.game.ActionResult;
import arena.game.ActionResult.TurnStartDamage;
import arena.game.BattleEngine;
import arena.game.ComputerAI;
import arena.model.ActionType;
import arena.model.Faction;
import arena.model.GameAction;
import arena.strategy.AIStrategy;
import arena.ui.ArenaAnimator.ActiveAnimation;
import arena.ui.UiState.InputPhase;
import arena.ui.UiState.ScreenMode;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Random;

/**
 * Thin Java2D battlefield canvas orchestrating the game loop, world backdrop,
 * hero slots, and the focused UI helpers ({@link ArenaAnimator}, {@link ArenaHud},
 * {@link ArenaOverlays}, {@link ArenaInputController}).
 */
public class ArenaCanvas extends JPanel {
    private static final long serialVersionUID = 1L;

    private ScreenMode screenMode = ScreenMode.START;
    private InputPhase inputPhase = InputPhase.CHOOSE_HERO;
    private Faction playerFaction = Faction.ICE;

    private transient BattleEngine engine;
    private transient ActionResult pendingResult;
    private final transient ComputerAI computerAI = new ComputerAI();
    private final transient ArenaAnimator animator = new ArenaAnimator(new Random());
    private final transient ArenaAudio audio = new ArenaAudio();
    private final transient ArenaHud hud = new ArenaHud();
    private final transient ArenaOverlays overlays = new ArenaOverlays();
    private final transient ArenaInputController input = new ArenaInputController(this, hud, overlays);

    static final double INTRO_DURATION = 2.50;
    static final double INTRO_VS_END = 0.85;
    static final double INTRO_COIN_END = 2.00;
    static final double ENEMY_BANNER_DURATION = 0.80;
    static final double ENEMY_ACTOR_DURATION = 0.50;
    static final double ENEMY_TELEGRAPH_DURATION = 0.80;
    static final double POST_ACTION_HOLD_DURATION = 1.55;
    static final double SINGLE_ANIM_DURATION = 0.78;
    static final double TEAM_ANIM_DURATION = 0.95;

    private int selectedHeroIndex = -1;
    private double stageTimer = 0;
    private double introElapsed = 0;
    private transient GameAction plannedEnemyAction = null;
    private String lastOutcomeSentence = "";
    private boolean lastActorWasPlayer = true;
    private long lastTickNanos = System.nanoTime();
    private final Timer loopTimer;

    private transient BufferedImage bgCache;
    private int bgCacheW = -1;
    private int bgCacheH = -1;
    private Faction bgCacheFaction;
    private final transient RoundRectangle2D.Double[] playerHitboxScratch = {
            new RoundRectangle2D.Double(), new RoundRectangle2D.Double()
    };
    private final transient RoundRectangle2D.Double[] enemyHitboxScratch = {
            new RoundRectangle2D.Double(), new RoundRectangle2D.Double()
    };

    public ArenaCanvas() {
        setBackground(new Color(14, 18, 28));
        setFocusable(true);

        this.engine = new BattleEngine(playerFaction);
        this.animator.resetForMatch(engine, playerFaction);

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                input.updateHover(e.getX(), e.getY());
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1) {
                    input.handleClick(e.getX(), e.getY());
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                input.handleKeyPressed(e.getKeyCode());
            }
        });

        loopTimer = new Timer(16, e -> tick());
        loopTimer.start();
    }

    void startAudio() {
        audio.start();
    }

    void stopAudio() {
        audio.stop();
    }

    void toggleMute() {
        audio.toggleMuted();
    }

    boolean isMuted() {
        return audio.isMuted();
    }

    ScreenMode getScreenMode() {
        return screenMode;
    }

    InputPhase getInputPhase() {
        return inputPhase;
    }

    Faction getPlayerFaction() {
        return playerFaction;
    }

    BattleEngine getEngine() {
        return engine;
    }

    int getSelectedHeroIndex() {
        return selectedHeroIndex;
    }

    double getIntroElapsed() {
        return introElapsed;
    }

    GameAction getPlannedEnemyAction() {
        return plannedEnemyAction;
    }

    String getLastOutcomeSentence() {
        return lastOutcomeSentence;
    }

    boolean isPausePhase() {
        return inputPhase == InputPhase.INTRO
                || inputPhase == InputPhase.ENEMY_BANNER
                || inputPhase == InputPhase.ENEMY_ACTOR
                || inputPhase == InputPhase.ENEMY_TELEGRAPH
                || inputPhase == InputPhase.POST_ACTION_HOLD;
    }

    void setDifficultyStrategy(AIStrategy strategy) {
        this.computerAI.setStrategy(strategy);
    }

    String getDifficultyName() {
        return this.computerAI.getStrategy().getName();
    }

    void startMatch(Faction faction) {
        this.playerFaction = faction;
        this.engine = new BattleEngine(faction);
        this.pendingResult = null;
        this.plannedEnemyAction = null;
        this.lastOutcomeSentence = "";
        this.screenMode = ScreenMode.BATTLE;
        this.selectedHeroIndex = -1;
        this.introElapsed = 0;
        this.stageTimer = INTRO_DURATION;
        this.inputPhase = InputPhase.INTRO;
        this.animator.resetForMatch(engine, faction);
        requestFocusInWindow();
    }

    void returnToStart() {
        this.screenMode = ScreenMode.START;
        this.pendingResult = null;
        this.plannedEnemyAction = null;
        this.lastOutcomeSentence = "";
        this.animator.setActiveAnimation(null);
        this.selectedHeroIndex = -1;
        this.stageTimer = 0;
        this.introElapsed = 0;
        this.inputPhase = InputPhase.CHOOSE_HERO;
    }

    /**
     * Advances ONLY the current timed pause stage (never the player's own choice).
     */
    void skipCurrentPause() {
        if (screenMode != ScreenMode.BATTLE) {
            return;
        }
        switch (inputPhase) {
            case INTRO -> finishIntro();
            case ENEMY_BANNER -> enterEnemyActorStage();
            case ENEMY_ACTOR -> enterEnemyTelegraphStage();
            case ENEMY_TELEGRAPH -> launchPlannedEnemyAction();
            case POST_ACTION_HOLD -> finishPostActionHold();
            default -> {
                // Never skip CHOOSE_HERO, CHOOSE_POWER, CHOOSE_TARGET, or ANIMATING.
            }
        }
    }

    private void finishIntro() {
        this.introElapsed = INTRO_DURATION;
        if (engine.isPlayerTurn()) {
            this.inputPhase = InputPhase.CHOOSE_HERO;
            this.stageTimer = 0;
            this.animator.showEvent("You move first!");
        } else {
            enterEnemyBannerStage();
        }
    }

    private void enterEnemyBannerStage() {
        this.selectedHeroIndex = -1;
        this.plannedEnemyAction = null;
        this.inputPhase = InputPhase.ENEMY_BANNER;
        this.stageTimer = ENEMY_BANNER_DURATION;
    }

    private void enterEnemyActorStage() {
        if (engine.isGameOver()) {
            screenMode = ScreenMode.GAME_OVER;
            return;
        }
        if (engine.isPlayerTurn()) {
            inputPhase = InputPhase.CHOOSE_HERO;
            stageTimer = 0;
            return;
        }
        if (engine.getLegalActions().isEmpty()) {
            screenMode = ScreenMode.GAME_OVER;
            return;
        }
        this.plannedEnemyAction = computerAI.chooseAction(engine);
        this.inputPhase = InputPhase.ENEMY_ACTOR;
        this.stageTimer = ENEMY_ACTOR_DURATION;
    }

    private void enterEnemyTelegraphStage() {
        if (plannedEnemyAction == null) {
            enterEnemyActorStage();
            return;
        }
        this.inputPhase = InputPhase.ENEMY_TELEGRAPH;
        this.stageTimer = ENEMY_TELEGRAPH_DURATION;
        this.animator.showEvent(buildTelegraphMessage(plannedEnemyAction));
    }

    private void launchPlannedEnemyAction() {
        GameAction action = this.plannedEnemyAction;
        this.plannedEnemyAction = null;
        if (action == null) {
            if (engine.isGameOver()) {
                screenMode = ScreenMode.GAME_OVER;
            } else if (!engine.isPlayerTurn() && !engine.getLegalActions().isEmpty()) {
                action = computerAI.chooseAction(engine);
            } else {
                inputPhase = InputPhase.CHOOSE_HERO;
                return;
            }
        }
        executeAnimatedAction(action, false);
    }

    private void finishPostActionHold() {
        if (engine.isGameOver()) {
            screenMode = ScreenMode.GAME_OVER;
            return;
        }
        if (engine.isPlayerTurn()) {
            inputPhase = InputPhase.CHOOSE_HERO;
            stageTimer = 0;
        } else {
            enterEnemyBannerStage();
        }
    }

    void selectHero(int index) {
        this.selectedHeroIndex = index;
        this.inputPhase = InputPhase.CHOOSE_POWER;
    }

    void enterTargetPhase() {
        this.inputPhase = InputPhase.CHOOSE_TARGET;
    }

    void backToPowerPhase() {
        this.inputPhase = InputPhase.CHOOSE_POWER;
    }

    void clearSelection() {
        this.selectedHeroIndex = -1;
        this.inputPhase = InputPhase.CHOOSE_HERO;
    }

    void tick() {
        long now = System.nanoTime();
        double dt = Math.min(0.05, Math.max(0.001, (now - lastTickNanos) / 1_000_000_000.0));
        lastTickNanos = now;

        int w = getWidth();
        int h = getHeight();
        double scale = computeScale(w, h);

        boolean animFinished = animator.tick(dt, engine, playerFaction, w, h, scale);
        if (animFinished) {
            afterActionAnimationFinished(w, h, scale);
        } else if (animator.getActiveAnimation() == null && screenMode == ScreenMode.BATTLE) {
            advanceTurnStateMachine(dt);
        }

        repaint();
        Toolkit.getDefaultToolkit().sync();
    }

    private void advanceTurnStateMachine(double dt) {
        if (engine.isGameOver() && inputPhase != InputPhase.POST_ACTION_HOLD) {
            screenMode = ScreenMode.GAME_OVER;
            return;
        }
        switch (inputPhase) {
            case INTRO -> {
                introElapsed += dt;
                stageTimer -= dt;
                if (stageTimer <= 0) {
                    finishIntro();
                }
            }
            case ENEMY_BANNER -> {
                stageTimer -= dt;
                if (stageTimer <= 0) {
                    enterEnemyActorStage();
                }
            }
            case ENEMY_ACTOR -> {
                stageTimer -= dt;
                if (stageTimer <= 0) {
                    enterEnemyTelegraphStage();
                }
            }
            case ENEMY_TELEGRAPH -> {
                stageTimer -= dt;
                if (stageTimer <= 0) {
                    launchPlannedEnemyAction();
                }
            }
            case POST_ACTION_HOLD -> {
                stageTimer -= dt;
                if (stageTimer <= 0) {
                    finishPostActionHold();
                }
            }
            case ANIMATING -> {
                if (engine.isPlayerTurn()) {
                    inputPhase = InputPhase.CHOOSE_HERO;
                } else {
                    enterEnemyBannerStage();
                }
            }
            default -> {
                if (!engine.isPlayerTurn()) {
                    enterEnemyBannerStage();
                }
            }
        }
    }

    void executeAnimatedAction(GameAction action, boolean isPlayerActor) {
        Team actorTeam = isPlayerActor ? engine.getPlayerTeam() : engine.getComputerTeam();
        Hero actor = actorTeam.getMember(action.actorIndex());

        ActiveAnimation anim = new ActiveAnimation();
        anim.isPlayerActor = isPlayerActor;
        anim.actorIndex = action.actorIndex();
        anim.type = action.type();
        anim.targetIndex = action.targetIndex();
        anim.faction = actor.getFaction();
        anim.duration = (action.type() == ActionType.TEAM_ATTACK) ? TEAM_ANIM_DURATION : SINGLE_ANIM_DURATION;

        String actorName = actor.getName();
        String targetName = (action.type() == ActionType.SINGLE_ATTACK)
                ? (isPlayerActor ? engine.getComputerTeam() : engine.getPlayerTeam())
                .getMember(action.targetIndex()).getName()
                : "";

        ActionResult result = engine.executeAction(action);
        anim.result = result;
        String sentence = buildPlainSentence(actorName, targetName, isPlayerActor, result);
        anim.pendingEventMessage = sentence;
        this.lastOutcomeSentence = sentence;
        this.lastActorWasPlayer = isPlayerActor;

        this.pendingResult = result;
        this.plannedEnemyAction = null;
        this.animator.setActiveAnimation(anim);
        this.inputPhase = InputPhase.ANIMATING;
        this.selectedHeroIndex = -1;
    }

    private String buildTelegraphMessage(GameAction action) {
        Hero actor = engine.getComputerTeam().getMember(action.actorIndex());
        return switch (action.type()) {
            case SINGLE_ATTACK -> {
                Hero victim = engine.getPlayerTeam().getMember(action.targetIndex());
                yield actor.getName() + " prepares Strike on your " + victim.getName();
            }
            case TEAM_ATTACK -> actor.getName() + " prepares Storm on your team";
            case SHARP_WEAPON -> actor.getName() + " equips Sharp Weapon (+8 ATK)";
            case SHIELD -> actor.getName() + " raises a Shield (-8 DMG)";
        };
    }

    private String buildPlainSentence(String actorName, String targetName, boolean actorIsPlayer, ActionResult result) {
        GameAction action = result.action();
        String targetLabel = actorIsPlayer ? targetName : "your " + targetName;
        switch (action.type()) {
            case SINGLE_ATTACK: {
                int idx = action.targetIndex();
                int dmg = result.directDamageFor(idx);
                if (result.wasDefeatedByAttack(idx)) {
                    return actorName + " defeated " + targetLabel + "!";
                }
                if (result.statusChanged()) {
                    String verb = switch (result.targetStateAfterHit()) {
                        case "Frozen" -> "froze";
                        case "Burning" -> "burned";
                        default -> "hit";
                    };
                    return actorName + " " + verb + " " + targetLabel + " for " + dmg;
                }
                return actorName + " hit " + targetLabel + " for " + dmg;
            }
            case TEAM_ATTACK:
                return actorName + " hit with Storm for " + result.totalDirectDamage() + " total damage";
            case SHARP_WEAPON:
                return actorName + " sharpened its blade (+8 ATK)";
            case SHIELD:
                return actorName + " raised a Shield (-8 DMG)";
            default:
                return "";
        }
    }

    private void afterActionAnimationFinished(int w, int h, double scale) {
        ActionResult result = this.pendingResult;
        this.pendingResult = null;

        String holdMessage = this.lastOutcomeSentence;
        if (result != null) {
            List<TurnStartDamage> ticks = result.turnStartDamages();
            if (!ticks.isEmpty()) {
                animator.showTurnStartDamages(ticks, w, h, scale);
                TurnStartDamage tick = ticks.get(ticks.size() - 1);
                String burnText = tick.heroName() + " takes " + tick.damage() + " burn damage";
                holdMessage = holdMessage.isEmpty() ? burnText : holdMessage + " • " + burnText;
            }
            if (result.turnSkipped()) {
                holdMessage = "Turn skipped — all heroes were frozen";
            }
        }

        if (!holdMessage.isEmpty()) {
            this.lastOutcomeSentence = holdMessage;
            this.animator.showEvent(holdMessage);
        }

        this.inputPhase = InputPhase.POST_ACTION_HOLD;
        this.stageTimer = POST_ACTION_HOLD_DURATION;
    }

    static double computeScale(int w, int h) {
        return Math.max(0.68, Math.min(1.38, Math.min(w / 1280.0, h / 720.0)));
    }

    static Point2D.Double getHeroCenter(int w, int h, boolean isPlayerSide, int index) {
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

        if (animator.getShakeStrength() > 0.2) {
            worldG.translate(animator.getShakeOffset(), animator.getShakeOffset());
        }

        ensureBgCache(w, h);
        if (bgCache != null) {
            worldG.drawImage(bgCache, 0, 0, null);
        }
        if (screenMode != ScreenMode.START) {
            drawHeroFactionGlows(worldG, w, h);
        }
        animator.drawAmbientParticles(worldG, w, h);
        if (screenMode != ScreenMode.START) {
            drawHeroes(worldG, w, h, scale);
        }
        animator.drawActiveEffects(worldG, w, h, scale);
        animator.drawBurstParticles(worldG);
        animator.drawFloatingTexts(worldG);
        worldG.dispose();

        Graphics2D hudG = (Graphics2D) g0.create();
        hudG.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        hudG.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        if (screenMode == ScreenMode.BATTLE) {
            hud.drawRestartCornerButton(hudG, w, scale, input.getHoveredButtonId() == 5);
            if (inputPhase == InputPhase.INTRO) {
                hud.drawMatchIntro(hudG, w, h, scale, introElapsed, engine.isPlayerTurn(), playerFaction);
            } else {
                hud.drawBannerAndEvent(hudG, w, scale, inputPhase, engine, playerFaction,
                        lastActorWasPlayer, animator.getLastEventMessage(), animator.getLastEventTimer());
                if (inputPhase == InputPhase.CHOOSE_POWER && selectedHeroIndex >= 0) {
                    hud.drawActionCards(hudG, w, h, scale, engine, selectedHeroIndex,
                            input.getHoveredCardIndex(), animator.getTime());
                }
            }
        } else if (screenMode == ScreenMode.START) {
            overlays.drawStartOverlay(hudG, w, h, scale, input.getHoveredButtonId(), getDifficultyName());
        } else if (screenMode == ScreenMode.GAME_OVER) {
            overlays.drawGameOverOverlay(hudG, w, h, scale, engine, playerFaction, input.getHoveredButtonId());
        }
        hud.drawMuteCornerButton(hudG, scale, input.getHoveredButtonId() == 8, audio.isMuted());

        hudG.dispose();
    }

    private void ensureBgCache(int w, int h) {
        if (bgCache != null && bgCacheW == w && bgCacheH == h && bgCacheFaction == playerFaction) {
            return;
        }
        bgCacheW = w;
        bgCacheH = h;
        bgCacheFaction = playerFaction;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        drawBackground(g, w, h);
        drawGround(g, w, h);
        g.dispose();
        bgCache = img;
    }

    private void drawBackground(Graphics2D g, int w, int h) {
        int horizonY = (int) (h * 0.65);

        // Single seamless vertical twilight sky gradient (no left/right split).
        g.setPaint(new java.awt.LinearGradientPaint(
                0f, 0f, 0f, horizonY,
                new float[]{0f, 0.55f, 1f},
                new Color[]{
                        new Color(17, 21, 44),   // deep twilight indigo
                        new Color(44, 38, 72),   // dusty plum
                        new Color(98, 68, 96)    // warm dusk horizon
                }));
        g.fillRect(0, 0, w, horizonY + 8);

        // Subtle deterministic twilight stars in the upper sky.
        Random starRng = new Random(2027L);
        for (int i = 0; i < 42; i++) {
            double sx = starRng.nextDouble() * w;
            double sy = starRng.nextDouble() * horizonY * 0.55;
            double sr = 1.0 + starRng.nextDouble() * 1.6;
            int alpha = 70 + starRng.nextInt(110);
            g.setColor(new Color(236, 240, 255, alpha));
            g.fill(new Ellipse2D.Double(sx, sy, sr, sr));
        }

        // Single centered soft dusk glow behind the arena ridge.
        g.setPaint(new RadialGradientPaint(
                new Point2D.Double(w / 2.0, horizonY),
                (float) (Math.max(w, h) * 0.42),
                new float[]{0f, 0.55f, 1f},
                new Color[]{
                        new Color(255, 206, 168, 82),
                        new Color(168, 118, 146, 38),
                        new Color(0, 0, 0, 0)
                }));
        g.fillRect(0, 0, w, horizonY + 8);

        // One continuous symmetrical distant mountain range spanning 0..w.
        int baseY = horizonY + 2;
        Polygon distantRidge = new Polygon(
                new int[]{
                        0, 0,
                        (int) (w * 0.10), (int) (w * 0.22), (int) (w * 0.34), (int) (w * 0.44),
                        (int) (w * 0.50),
                        (int) (w * 0.56), (int) (w * 0.66), (int) (w * 0.78), (int) (w * 0.90),
                        w, w
                },
                new int[]{
                        baseY, (int) (h * 0.44),
                        (int) (h * 0.36), (int) (h * 0.45), (int) (h * 0.33), (int) (h * 0.48),
                        (int) (h * 0.41),
                        (int) (h * 0.48), (int) (h * 0.33), (int) (h * 0.45), (int) (h * 0.36),
                        (int) (h * 0.44), baseY
                },
                13);
        g.setColor(new Color(46, 40, 68, 195));
        g.fillPolygon(distantRidge);

        // Closer continuous symmetrical silhouette range.
        Polygon nearRidge = new Polygon(
                new int[]{
                        0, 0,
                        (int) (w * 0.13), (int) (w * 0.27), (int) (w * 0.39),
                        (int) (w * 0.50),
                        (int) (w * 0.61), (int) (w * 0.73), (int) (w * 0.87),
                        w, w
                },
                new int[]{
                        baseY, (int) (h * 0.50),
                        (int) (h * 0.42), (int) (h * 0.54), (int) (h * 0.46),
                        (int) (h * 0.56),
                        (int) (h * 0.46), (int) (h * 0.54), (int) (h * 0.42),
                        (int) (h * 0.50), baseY
                },
                11);
        g.setColor(new Color(30, 29, 49, 238));
        g.fillPolygon(nearRidge);
    }

    private void drawGround(Graphics2D g, int w, int h) {
        int horizonY = (int) (h * 0.65);

        // One continuous slate-twilight floor with zero left/right split.
        g.setPaint(new java.awt.LinearGradientPaint(
                0f, horizonY, 0f, h,
                new float[]{0f, 0.45f, 1f},
                new Color[]{
                        new Color(48, 46, 68),
                        new Color(28, 28, 44),
                        new Color(14, 15, 25)
                }));
        g.fillRect(0, horizonY, w, h - horizonY);

        // Subtle continuous horizon mist line.
        g.setColor(new Color(235, 214, 210, 62));
        g.setStroke(new BasicStroke(1.8f));
        g.drawLine(0, horizonY, w, horizonY);

        double ringW = w * 0.30;
        double ringH = h * 0.14;
        g.setColor(new Color(236, 230, 245, 42));
        g.setStroke(new BasicStroke(2.5f));
        g.draw(new Ellipse2D.Double(w / 2.0 - ringW / 2, h * 0.72 - ringH / 2, ringW, ringH));
        g.setColor(new Color(236, 230, 245, 24));
        g.draw(new Ellipse2D.Double(w / 2.0 - ringW * 0.36, h * 0.72 - ringH * 0.36, ringW * 0.72, ringH * 0.72));
    }

    private void drawHeroFactionGlows(Graphics2D g, int w, int h) {
        drawSideGlow(g, w * 0.21, h * 0.67, Math.min(w, h) * 0.42, playerFaction);
        drawSideGlow(g, w * 0.79, h * 0.67, Math.min(w, h) * 0.42, playerFaction.opposite());
    }

    private transient RadialGradientPaint cachedLeftGlow;
    private transient RadialGradientPaint cachedRightGlow;
    private Faction cachedGlowFaction;
    private double cachedGlowW = -1;
    private double cachedGlowH = -1;

    private void drawSideGlow(Graphics2D g, double cx, double cy, double radius, Faction faction) {
        if (cachedGlowFaction != playerFaction || Math.abs(cachedGlowW - getWidth()) > 1
                || Math.abs(cachedGlowH - getHeight()) > 1) {
            cachedGlowFaction = playerFaction;
            cachedGlowW = getWidth();
            cachedGlowH = getHeight();
            Color lGlow = ThemeColors.toColor(ThemeColors.themeOf(playerFaction).glow(), 56);
            Color rGlow = ThemeColors.toColor(ThemeColors.themeOf(playerFaction.opposite()).glow(), 56);
            double r = Math.min(cachedGlowW, cachedGlowH) * 0.42;
            cachedLeftGlow = new RadialGradientPaint(
                    new Point2D.Double(cachedGlowW * 0.21, cachedGlowH * 0.67), (float) r,
                    new float[]{0f, 1f}, new Color[]{lGlow, new Color(lGlow.getRed(), lGlow.getGreen(), lGlow.getBlue(), 0)});
            cachedRightGlow = new RadialGradientPaint(
                    new Point2D.Double(cachedGlowW * 0.79, cachedGlowH * 0.67), (float) r,
                    new float[]{0f, 1f}, new Color[]{rGlow, new Color(rGlow.getRed(), rGlow.getGreen(), rGlow.getBlue(), 0)});
        }
        g.setPaint(faction == playerFaction ? cachedLeftGlow : cachedRightGlow);
        g.fill(new Ellipse2D.Double(cx - radius, cy - radius * 0.65, radius * 2, radius * 1.3));
    }

    private void drawHeroes(Graphics2D g, int w, int h, double scale) {
        Team pt = engine.getPlayerTeam();
        Team et = engine.getComputerTeam();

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

        ActiveAnimation anim = animator.getActiveAnimation();
        if (anim != null && anim.isPlayerActor == isPlayerSide && anim.actorIndex == index) {
            double progress = anim.elapsed / anim.duration;
            if (anim.type == ActionType.SINGLE_ATTACK) {
                Point2D.Double target = getHeroCenter(w, h, !isPlayerSide, anim.targetIndex);
                double lunge = Math.sin(Math.min(1.0, progress) * Math.PI);
                drawX += (target.x - base.x) * lunge * 0.56;
                drawY += (target.y - base.y) * lunge * 0.56;
            } else if (anim.type == ActionType.TEAM_ATTACK) {
                double lift = Math.sin(Math.min(1.0, progress) * Math.PI);
                drawY -= 32 * scale * lift;
            }
        }

        boolean hovered = screenMode == ScreenMode.BATTLE && (isPlayerSide
                ? input.getHoveredPlayerHero() == index
                : input.getHoveredEnemyHero() == index);
        boolean enemyAttackingHighlight = screenMode == ScreenMode.BATTLE && !isPlayerSide
                && plannedEnemyAction != null
                && (inputPhase == InputPhase.ENEMY_ACTOR || inputPhase == InputPhase.ENEMY_TELEGRAPH)
                && plannedEnemyAction.actorIndex() == index;
        boolean selected = screenMode == ScreenMode.BATTLE
                && ((isPlayerSide && selectedHeroIndex == index) || enemyAttackingHighlight);
        boolean enemyTargetMarker = screenMode == ScreenMode.BATTLE && isPlayerSide
                && inputPhase == InputPhase.ENEMY_TELEGRAPH && plannedEnemyAction != null && hero.isAlive()
                && ((plannedEnemyAction.type() == ActionType.SINGLE_ATTACK
                        && plannedEnemyAction.targetIndex() == index)
                    || plannedEnemyAction.type() == ActionType.TEAM_ATTACK);
        boolean isTarget = screenMode == ScreenMode.BATTLE && hero.isAlive()
                && ((!isPlayerSide && inputPhase == InputPhase.CHOOSE_TARGET) || enemyTargetMarker);

        HeroRenderer.drawHero(g, hero, drawX, drawY, scale * 1.15, isPlayerSide,
                animator.getTime(), hovered, selected, isTarget,
                animator.getHitFlash(isPlayerSide, index),
                animator.getDeathFade(isPlayerSide, index));

        RoundRectangle2D.Double box = isPlayerSide ? playerHitboxScratch[index] : enemyHitboxScratch[index];
        box.setRoundRect(base.x - 86 * scale, base.y - 315 * scale, 172 * scale, 335 * scale, 24, 24);
        input.setHeroHitbox(isPlayerSide, index, box);

        double hudTop = (hero.isAlive() ? drawY - 305 * scale : drawY - 120 * scale);
        HeroRenderer.drawOverheadHud(g, hero, drawX, hudTop, scale,
                animator.getDisplayedHp(isPlayerSide, index), animator.getTime());
    }
}
