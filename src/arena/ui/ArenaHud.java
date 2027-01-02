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
    private RoundRectangle2D muteCornerBtn = new RoundRectangle2D.Double();
    private final RoundRectangle2D[] cardHitboxes = new RoundRectangle2D[4];

    private double cachedScale = -1;
    private Font restartFont;
    private Font bannerFont;
    private Font eventFont;
    private Font cardTitleFont;
    private Font cardDescFont;
    private Font cardStampFont;
    private Font badgeFont;
    private BasicStroke bannerStroke;
    private BasicStroke cardHoverStroke;
    private BasicStroke cardNormalStroke;
    private static final BasicStroke THIN_STROKE = new BasicStroke(1.6f);
    private static final BasicStroke BADGE_STROKE = new BasicStroke(1.8f);
    private static final AlphaComposite DISABLED_ALPHA = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f);

    private void ensureFonts(double scale) {
        if (Math.abs(scale - cachedScale) < 0.005) {
            return;
        }
        cachedScale = scale;
        restartFont = UiFonts.display(Math.max(15, (float) (17 * scale)));
        bannerFont = UiFonts.display(Math.max(22, (float) (32 * scale)));
        eventFont = UiFonts.readable(Font.BOLD, Math.max(13, (float) (16 * scale)));
        cardTitleFont = UiFonts.display(Math.max(17, (float) (22 * scale)));
        cardDescFont = UiFonts.readable(Font.PLAIN, Math.max(11, (float) (12.5 * scale)));
        cardStampFont = UiFonts.readable(Font.BOLD, Math.max(10, (float) (11 * scale)));
        badgeFont = UiFonts.readable(Font.BOLD, Math.max(12, (float) (15 * scale)));
        bannerStroke = new BasicStroke((float) (3.0 * scale));
        cardHoverStroke = new BasicStroke((float) (3.5 * scale));
        cardNormalStroke = new BasicStroke((float) (2.2 * scale));
    }

    RoundRectangle2D getRestartCornerBtn() {
        return restartCornerBtn;
    }

    RoundRectangle2D getMuteCornerBtn() {
        return muteCornerBtn;
    }

    RoundRectangle2D[] getCardHitboxes() {
        return cardHitboxes;
    }

    void drawMuteCornerButton(Graphics2D g, double scale, boolean hovered, boolean muted) {
        ensureFonts(scale);
        double margin = Math.max(16, 24 * scale);
        double bw = Math.max(96, 118 * scale);
        double bh = Math.max(34, 38 * scale);
        double bx = margin;
        double by = Math.max(14, 22 * scale);
        muteCornerBtn = new RoundRectangle2D.Double(bx, by, bw, bh, 18 * scale, 18 * scale);

        g.setColor(hovered ? new Color(56, 68, 92, 235) : new Color(20, 26, 38, 195));
        g.fill(muteCornerBtn);
        g.setColor(muted ? new Color(255, 160, 120, 180) : new Color(255, 255, 255, 140));
        g.setStroke(THIN_STROKE);
        g.draw(muteCornerBtn);

        g.setFont(restartFont);
        FontMetrics fm = g.getFontMetrics();
        String label = muted ? "Muted (M)" : "Sound (M)";
        g.setColor(muted ? new Color(255, 200, 170) : Color.WHITE);
        g.drawString(label,
                (int) (bx + (bw - fm.stringWidth(label)) / 2.0),
                (int) (by + (bh + fm.getAscent() - fm.getDescent()) / 2.0));
    }

    void drawRestartCornerButton(Graphics2D g, int w, double scale, boolean hovered) {
        ensureFonts(scale);
        double margin = Math.max(16, 24 * scale);
        double bw = Math.max(94, 116 * scale);
        double bh = Math.max(34, 38 * scale);
        double bx = Math.max(margin, w - bw - margin);
        double by = Math.max(14, 22 * scale);
        restartCornerBtn = new RoundRectangle2D.Double(bx, by, bw, bh, 18 * scale, 18 * scale);

        g.setColor(hovered ? new Color(56, 68, 92, 235) : new Color(20, 26, 38, 195));
        g.fill(restartCornerBtn);
        g.setColor(new Color(255, 255, 255, 140));
        g.setStroke(THIN_STROKE);
        g.draw(restartCornerBtn);

        g.setFont(restartFont);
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
        ensureFonts(scale);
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
        g.setStroke(bannerStroke);
        g.draw(new RoundRectangle2D.Double(bx, by, bannerW, bannerH, 28 * scale, 28 * scale));

        g.setFont(bannerFont);
        FontMetrics fm = g.getFontMetrics();
        int tx = (int) (w / 2.0 - fm.stringWidth(bannerText) / 2.0);
        int ty = (int) (by + (bannerH + fm.getAscent() - fm.getDescent()) / 2.0);
        g.setColor(Color.WHITE);
        g.drawString(bannerText, tx, ty);

        if (!lastEventMessage.isEmpty() && lastEventTimer > 0) {
            float alpha = (float) Math.min(1.0, lastEventTimer * 0.9);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            g.setFont(eventFont);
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
        ensureFonts(scale);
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
            g.setStroke(hovered ? cardHoverStroke : cardNormalStroke);
            g.draw(cardHitboxes[i]);

            if (!allowed) {
                g.setComposite(DISABLED_ALPHA);
            }
            HeroRenderer.drawActionIcon(g, CARD_TYPES[i], hero.getFaction(),
                    cx + 42 * scale, cy + cardH / 2, 26 * scale, time);

            g.setColor(allowed ? Color.WHITE : new Color(150, 156, 168));
            g.setFont(cardTitleFont);
            g.drawString(CARD_TITLES[i], (int) (cx + 76 * scale), (int) (cy + 48 * scale));

            g.setColor(allowed ? new Color(210, 220, 236) : new Color(130, 136, 148));
            g.setFont(cardDescFont);
            g.drawString(descriptions[i], (int) (cx + 76 * scale), (int) (cy + 74 * scale));

            g.setComposite(AlphaComposite.SrcOver);

            if (!allowed) {
                String stamp = (CARD_TYPES[i] == ActionType.TEAM_ATTACK)
                        ? ("READY IN " + stormCd + " TURN" + (stormCd == 1 ? "" : "S"))
                        : "EQUIPPED";
                g.setFont(cardStampFont);
                g.setColor(new Color(255, 200, 112, 240));
                g.drawString(stamp, (int) (cx + 76 * scale), (int) (cy + 95 * scale));

                if (CARD_TYPES[i] == ActionType.TEAM_ATTACK && stormCd > 0) {
                    double br = 15 * scale;
                    double bcx = cx + cardW - br - 8 * scale;
                    double bcy = cy + br + 8 * scale;
                    g.setColor(new Color(214, 118, 42));
                    g.fill(new Ellipse2D.Double(bcx - br, bcy - br, br * 2, br * 2));
                    g.setColor(Color.WHITE);
                    g.setStroke(BADGE_STROKE);
                    g.draw(new Ellipse2D.Double(bcx - br, bcy - br, br * 2, br * 2));
                    g.setFont(badgeFont);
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
