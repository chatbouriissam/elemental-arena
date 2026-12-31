package arena.ui;

import arena.composite.Hero;
import arena.game.BattleEngine;
import arena.model.ActionType;
import arena.model.Faction;
import arena.model.FactionTheme;
import arena.ui.UiState.InputPhase;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Draws the in-battle HUD: corner Restart button, guiding banner, short event pill,
 * and the four action cards. All action legality queries come directly from {@link BattleEngine}.
 */
class ArenaHud {
    static final ActionType[] CARD_TYPES = {
            ActionType.SINGLE_ATTACK, ActionType.TEAM_ATTACK,
            ActionType.SHARP_WEAPON, ActionType.SHIELD
    };
    private static final String[] CARD_TITLES = {"Strike", "Storm", "Sword", "Shield"};

    private RoundRectangle2D restartCornerBtn = new RoundRectangle2D.Double();
    private final RoundRectangle2D[] cardHitboxes = new RoundRectangle2D[4];

    RoundRectangle2D getRestartCornerBtn() {
        return restartCornerBtn;
    }

    RoundRectangle2D[] getCardHitboxes() {
        return cardHitboxes;
    }

    void drawRestartCornerButton(Graphics2D g, int w, double scale, boolean hovered) {
        double margin = Math.max(16, 24 * scale);
        double bw = Math.max(94, 116 * scale);
        double bh = Math.max(34, 38 * scale);
        double bx = Math.max(margin, w - bw - margin);
        double by = Math.max(14, 22 * scale);
        restartCornerBtn = new RoundRectangle2D.Double(bx, by, bw, bh, 18 * scale, 18 * scale);

        g.setColor(hovered ? new Color(56, 68, 92, 235) : new Color(20, 26, 38, 195));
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

    void drawBannerAndEvent(Graphics2D g, int w, double scale, InputPhase inputPhase,
                            BattleEngine engine, Faction playerFaction,
                            String lastEventMessage, double lastEventTimer) {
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
            default: {
                // During ANIMATING, engine turn already flipped; show the opposite of the next turn.
                boolean actorWasPlayer = !engine.isPlayerTurn();
                bannerText = actorWasPlayer ? "Your turn" : "Enemy turn";
                accent = actorWasPlayer
                        ? ThemeColors.toColor(ThemeColors.themeOf(playerFaction).accent())
                        : new Color(196, 128, 255);
                break;
            }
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

    void drawActionCards(Graphics2D g, int w, int h, double scale, BattleEngine engine,
                         int selectedHeroIndex, int hoveredCardIndex, double time) {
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

            if (!allowed) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
            }
            HeroRenderer.drawActionIcon(g, CARD_TYPES[i], hero.getFaction(),
                    cx + 42 * scale, cy + cardH / 2, 26 * scale, time);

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
}
