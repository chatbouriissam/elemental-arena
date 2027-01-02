package arena.ui;

import arena.composite.Hero;
import arena.game.BattleEngine;
import arena.model.ActionType;
import arena.model.Faction;
import arena.model.GameAction;
import arena.strategy.RandomStrategy;
import arena.strategy.TacticalStrategy;
import arena.ui.UiState.InputPhase;
import arena.ui.UiState.ScreenMode;

import java.awt.Cursor;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Handles mouse hover, mouse click, and keyboard input for {@link ArenaCanvas}.
 * Delegates all rule checks to {@link BattleEngine}.
 */
class ArenaInputController {
    private final ArenaCanvas canvas;
    private final ArenaHud hud;
    private final ArenaOverlays overlays;

    private final RoundRectangle2D[] playerHitboxes = new RoundRectangle2D[2];
    private final RoundRectangle2D[] enemyHitboxes = new RoundRectangle2D[2];

    private int hoveredPlayerHero = -1;
    private int hoveredEnemyHero = -1;
    private int hoveredCardIndex = -1;
    private int hoveredButtonId = -1;

    ArenaInputController(ArenaCanvas canvas, ArenaHud hud, ArenaOverlays overlays) {
        this.canvas = canvas;
        this.hud = hud;
        this.overlays = overlays;
    }

    RoundRectangle2D[] getPlayerHitboxes() {
        return playerHitboxes;
    }

    RoundRectangle2D[] getEnemyHitboxes() {
        return enemyHitboxes;
    }

    int getHoveredPlayerHero() {
        return hoveredPlayerHero;
    }

    int getHoveredEnemyHero() {
        return hoveredEnemyHero;
    }

    int getHoveredCardIndex() {
        return hoveredCardIndex;
    }

    int getHoveredButtonId() {
        return hoveredButtonId;
    }

    void setHeroHitbox(boolean isPlayerSide, int index, RoundRectangle2D box) {
        if (isPlayerSide) {
            playerHitboxes[index] = box;
        } else {
            enemyHitboxes[index] = box;
        }
    }

    void updateHover(int mx, int my) {
        hoveredPlayerHero = -1;
        hoveredEnemyHero = -1;
        hoveredCardIndex = -1;
        hoveredButtonId = -1;

        ScreenMode mode = canvas.getScreenMode();
        if (hud.getMuteCornerBtn().contains(mx, my)) {
            hoveredButtonId = 8;
            canvas.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            return;
        }
        if (mode == ScreenMode.START) {
            if (overlays.getStartIceBtn().contains(mx, my)) hoveredButtonId = 1;
            else if (overlays.getStartFireBtn().contains(mx, my)) hoveredButtonId = 2;
            else if (overlays.getEasyBtn().contains(mx, my)) hoveredButtonId = 6;
            else if (overlays.getHardBtn().contains(mx, my)) hoveredButtonId = 7;
            canvas.setCursor(Cursor.getPredefinedCursor(hoveredButtonId > 0 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            return;
        }

        if (mode == ScreenMode.GAME_OVER) {
            if (overlays.getPlayAgainBtn().contains(mx, my)) hoveredButtonId = 3;
            else if (overlays.getSwitchFactionBtn().contains(mx, my)) hoveredButtonId = 4;
            canvas.setCursor(Cursor.getPredefinedCursor(hoveredButtonId > 0 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            return;
        }

        if (hud.getRestartCornerBtn().contains(mx, my)) {
            hoveredButtonId = 5;
        }

        BattleEngine engine = canvas.getEngine();
        InputPhase phase = canvas.getInputPhase();

        if (phase == InputPhase.CHOOSE_HERO || phase == InputPhase.CHOOSE_POWER) {
            for (int i = 0; i < 2; i++) {
                Hero h = engine.getPlayerTeam().getMember(i);
                if (h.isAlive() && h.canAct() && playerHitboxes[i] != null && playerHitboxes[i].contains(mx, my)) {
                    hoveredPlayerHero = i;
                }
            }
        }
        if (phase == InputPhase.CHOOSE_POWER) {
            RoundRectangle2D[] cards = hud.getCardHitboxes();
            for (int i = 0; i < 4; i++) {
                if (cards[i] != null && cards[i].contains(mx, my)
                        && engine.isActionAllowed(canvas.getSelectedHeroIndex(), ArenaHud.CARD_TYPES[i])) {
                    hoveredCardIndex = i;
                }
            }
        }
        if (phase == InputPhase.CHOOSE_TARGET) {
            for (int i = 0; i < 2; i++) {
                Hero e = engine.getComputerTeam().getMember(i);
                if (e.isAlive() && enemyHitboxes[i] != null && enemyHitboxes[i].contains(mx, my)) {
                    hoveredEnemyHero = i;
                }
            }
        }

        boolean hand = hoveredButtonId > 0 || hoveredPlayerHero >= 0 || hoveredEnemyHero >= 0 || hoveredCardIndex >= 0;
        canvas.setCursor(Cursor.getPredefinedCursor(hand ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
    }

    void handleClick(int mx, int my) {
        ScreenMode mode = canvas.getScreenMode();
        if (hud.getMuteCornerBtn().contains(mx, my)) {
            canvas.toggleMute();
            return;
        }
        if (mode == ScreenMode.START) {
            if (overlays.getEasyBtn().contains(mx, my)) {
                canvas.setDifficultyStrategy(new RandomStrategy());
            } else if (overlays.getHardBtn().contains(mx, my)) {
                canvas.setDifficultyStrategy(new TacticalStrategy());
            } else if (overlays.getStartIceBtn().contains(mx, my)) {
                canvas.startMatch(Faction.ICE);
            } else if (overlays.getStartFireBtn().contains(mx, my)) {
                canvas.startMatch(Faction.FIRE);
            }
            return;
        }

        if (mode == ScreenMode.GAME_OVER) {
            if (overlays.getPlayAgainBtn().contains(mx, my)) {
                canvas.startMatch(canvas.getPlayerFaction());
            } else if (overlays.getSwitchFactionBtn().contains(mx, my)) {
                canvas.returnToStart();
            }
            return;
        }

        if (hud.getRestartCornerBtn().contains(mx, my)) {
            canvas.returnToStart();
            return;
        }

        BattleEngine engine = canvas.getEngine();
        InputPhase phase = canvas.getInputPhase();

        if (canvas.isPausePhase()) {
            canvas.skipCurrentPause();
            return;
        }

        if (phase == InputPhase.CHOOSE_HERO) {
            for (int i = 0; i < 2; i++) {
                Hero h = engine.getPlayerTeam().getMember(i);
                if (h.isAlive() && h.canAct() && playerHitboxes[i] != null && playerHitboxes[i].contains(mx, my)) {
                    canvas.selectHero(i);
                    return;
                }
            }
        } else if (phase == InputPhase.CHOOSE_POWER) {
            RoundRectangle2D[] cards = hud.getCardHitboxes();
            int selected = canvas.getSelectedHeroIndex();
            for (int i = 0; i < 4; i++) {
                if (cards[i] != null && cards[i].contains(mx, my)
                        && engine.isActionAllowed(selected, ArenaHud.CARD_TYPES[i])) {
                    ActionType chosen = ArenaHud.CARD_TYPES[i];
                    if (chosen == ActionType.SINGLE_ATTACK) {
                        canvas.enterTargetPhase();
                    } else {
                        canvas.executeAnimatedAction(new GameAction(selected, chosen, -1), true);
                    }
                    return;
                }
            }
            for (int i = 0; i < 2; i++) {
                Hero h = engine.getPlayerTeam().getMember(i);
                if (h.isAlive() && h.canAct() && playerHitboxes[i] != null && playerHitboxes[i].contains(mx, my)) {
                    canvas.selectHero(i);
                    return;
                }
            }
            canvas.clearSelection();
        } else if (phase == InputPhase.CHOOSE_TARGET) {
            for (int i = 0; i < 2; i++) {
                Hero e = engine.getComputerTeam().getMember(i);
                if (e.isAlive() && enemyHitboxes[i] != null && enemyHitboxes[i].contains(mx, my)) {
                    canvas.executeAnimatedAction(GameAction.singleAttack(canvas.getSelectedHeroIndex(), i), true);
                    return;
                }
            }
            canvas.backToPowerPhase();
        }
    }

    void handleKeyPressed(int keyCode) {
        if (keyCode == KeyEvent.VK_M) {
            canvas.toggleMute();
            return;
        }
        if (canvas.getScreenMode() == ScreenMode.BATTLE) {
            if (keyCode == KeyEvent.VK_SPACE && canvas.isPausePhase()) {
                canvas.skipCurrentPause();
                return;
            }
            if (keyCode == KeyEvent.VK_ESCAPE) {
                if (canvas.getInputPhase() == InputPhase.CHOOSE_TARGET) {
                    canvas.backToPowerPhase();
                } else if (canvas.getInputPhase() == InputPhase.CHOOSE_POWER) {
                    canvas.clearSelection();
                }
            }
        }
    }
}
