package arena.ui;

import arena.composite.Hero;
import arena.composite.Team;
import arena.game.BattleEngine;
import arena.game.ComputerAI;
import arena.model.ActionType;
import arena.model.Faction;
import arena.model.FactionTheme;
import arena.model.GameAction;
import arena.strategy.AIStrategy;
import arena.ui.ArenaAnimator.ActiveAnimation;
import arena.ui.UiState.InputPhase;
import arena.ui.UiState.ScreenMode;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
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
    private final transient ComputerAI computerAI = new ComputerAI();
    private final transient ArenaAnimator animator = new ArenaAnimator(new Random());
    private final transient ArenaHud hud = new ArenaHud();
    private final transient ArenaOverlays overlays = new ArenaOverlays();
    private final transient ArenaInputController input = new ArenaInputController(this, hud, overlays);

    private int selectedHeroIndex = -1;
    private double enemyDelayTimer = 0;
    private long lastTickNanos = System.nanoTime();
    private final Timer loopTimer;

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

    void setDifficultyStrategy(AIStrategy strategy) {
        this.computerAI.setStrategy(strategy);
    }

    String getDifficultyName() {
        return this.computerAI.getStrategy().getName();
    }

    void startMatch(Faction faction) {
        this.playerFaction = faction;
        this.engine = new BattleEngine(faction);
        this.screenMode = ScreenMode.BATTLE;
        this.selectedHeroIndex = -1;
        this.enemyDelayTimer = 0;
        this.animator.resetForMatch(engine, faction);
        if (engine.isPlayerTurn()) {
            this.inputPhase = InputPhase.CHOOSE_HERO;
            this.animator.showEvent("You move first!");
        } else {
            this.inputPhase = InputPhase.ENEMY_TURN;
            this.enemyDelayTimer = 0.75;
            this.animator.showEvent("Enemy moves first!");
        }
        requestFocusInWindow();
    }

    void returnToStart() {
        this.screenMode = ScreenMode.START;
        this.animator.setActiveAnimation(null);
        this.selectedHeroIndex = -1;
        this.inputPhase = InputPhase.CHOOSE_HERO;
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
            afterActionAnimationFinished();
        } else if (animator.getActiveAnimation() == null && screenMode == ScreenMode.BATTLE) {
            advanceTurnStateMachine(dt);
        }

        repaint();
    }

    private void advanceTurnStateMachine(double dt) {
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
            selectedHeroIndex = -1;
            inputPhase = InputPhase.ENEMY_TURN;
            enemyDelayTimer = 0.45;
        } else if (inputPhase == InputPhase.ANIMATING) {
            inputPhase = InputPhase.CHOOSE_HERO;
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

        engine.executeAction(action);

        anim.pendingEventMessage = buildShortMessage(
                actorName, targetName, action, isPlayerActor,
                anim.enemyPrevHp, anim.playerPrevHp,
                anim.enemyPrevState, anim.playerPrevState
        );

        this.animator.setActiveAnimation(anim);
        this.inputPhase = InputPhase.ANIMATING;
        this.selectedHeroIndex = -1;
    }

    private String buildShortMessage(String actorName, String targetName, GameAction action,
                                     boolean isPlayerActor, int[] prevEnemyHp, int[] prevPlayerHp,
                                     String[] prevEnemyState, String[] prevPlayerState) {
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

    private void afterActionAnimationFinished() {
        if (engine.isGameOver()) {
            screenMode = ScreenMode.GAME_OVER;
            return;
        }
        List<String> log = engine.getBattleLog();
        if (!log.isEmpty()) {
            String tail = log.get(log.size() - 1);
            if (tail.contains("burn damage")) {
                animator.showEvent(tail);
            }
            for (int i = Math.max(0, log.size() - 5); i < log.size(); i++) {
                if (log.get(i).contains("turn skipped")) {
                    animator.showEvent("Turn skipped — all heroes were frozen!");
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

        drawBackground(worldG, w, h);
        drawGround(worldG, w, h);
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
            hud.drawBannerAndEvent(hudG, w, scale, inputPhase, engine, playerFaction,
                    animator.getLastEventMessage(), animator.getLastEventTimer());
            if (inputPhase == InputPhase.CHOOSE_POWER && selectedHeroIndex >= 0) {
                hud.drawActionCards(hudG, w, h, scale, engine, selectedHeroIndex,
                        input.getHoveredCardIndex(), animator.getTime());
            }
        } else if (screenMode == ScreenMode.START) {
            overlays.drawStartOverlay(hudG, w, h, scale, input.getHoveredButtonId(), getDifficultyName());
        } else if (screenMode == ScreenMode.GAME_OVER) {
            overlays.drawGameOverOverlay(hudG, w, h, scale, engine, playerFaction, input.getHoveredButtonId());
        }

        hudG.dispose();
    }

    private void drawBackground(Graphics2D g, int w, int h) {
        FactionTheme leftTheme = ThemeColors.themeOf(playerFaction);
        FactionTheme rightTheme = ThemeColors.themeOf(playerFaction.opposite());
        Color leftSkyTop = ThemeColors.toColor(leftTheme.skyTop());
        Color rightSkyTop = ThemeColors.toColor(rightTheme.skyTop());
        Color leftHorizon = ThemeColors.toColor(leftTheme.horizon(), 165);
        Color rightHorizon = ThemeColors.toColor(rightTheme.horizon(), 165);

        g.setPaint(new GradientPaint(0, 0, leftSkyTop, w, 0, rightSkyTop));
        g.fillRect(0, 0, w, (int) (h * 0.72));

        g.setPaint(new GradientPaint(0, (int) (h * 0.68), leftHorizon,
                w / 2f, (int) (h * 0.25), new Color(0, 0, 0, 0)));
        g.fillRect(0, 0, w / 2 + 80, (int) (h * 0.72));

        g.setPaint(new GradientPaint(w, (int) (h * 0.68), rightHorizon,
                w / 2f, (int) (h * 0.25), new Color(0, 0, 0, 0)));
        g.fillRect(w / 2 - 80, 0, w / 2 + 80, (int) (h * 0.72));

        g.setPaint(new RadialGradientPaint(new Point2D.Double(w / 2.0, h * 0.62), (float) (w * 0.26),
                new float[]{0f, 1f}, new Color[]{new Color(255, 228, 178, 95), new Color(255, 228, 178, 0)}));
        g.fillRect(0, (int) (h * 0.2), w, (int) (h * 0.55));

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

        g.setPaint(new GradientPaint(0, horizonY, new Color(0, 0, 0, 0), 0, h, new Color(10, 12, 20, 200)));
        g.fillRect(0, horizonY, w, h - horizonY);

        g.setColor(new Color(255, 240, 220, 75));
        g.setStroke(new BasicStroke(2f));
        g.drawLine(0, horizonY, w, horizonY);

        double ringW = w * 0.30;
        double ringH = h * 0.14;
        g.setColor(new Color(255, 255, 255, 42));
        g.setStroke(new BasicStroke(2.5f));
        g.draw(new Ellipse2D.Double(w / 2.0 - ringW / 2, h * 0.72 - ringH / 2, ringW, ringH));
        g.setColor(new Color(255, 255, 255, 24));
        g.draw(new Ellipse2D.Double(w / 2.0 - ringW * 0.36, h * 0.72 - ringH * 0.36, ringW * 0.72, ringH * 0.72));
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
        boolean selected = screenMode == ScreenMode.BATTLE && isPlayerSide && selectedHeroIndex == index;
        boolean isTarget = screenMode == ScreenMode.BATTLE && !isPlayerSide
                && inputPhase == InputPhase.CHOOSE_TARGET && hero.isAlive();

        HeroRenderer.drawHero(g, hero, drawX, drawY, scale * 1.15, isPlayerSide,
                animator.getTime(), hovered, selected, isTarget,
                animator.getHitFlash(isPlayerSide, index),
                animator.getDeathFade(isPlayerSide, index));

        RoundRectangle2D box = new RoundRectangle2D.Double(
                base.x - 86 * scale, base.y - 315 * scale, 172 * scale, 335 * scale, 24, 24);
        input.setHeroHitbox(isPlayerSide, index, box);

        double hudTop = (hero.isAlive() ? drawY - 305 * scale : drawY - 120 * scale);
        HeroRenderer.drawOverheadHud(g, hero, drawX, hudTop, scale,
                animator.getDisplayedHp(isPlayerSide, index), animator.getTime());
    }
}
