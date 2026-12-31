package arena.ui;

import arena.game.BattleEngine;
import arena.model.Faction;
import arena.model.FactionTheme;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Draws the full-screen Start and Game Over overlays and tracks their button bounds.
 */
class ArenaOverlays {
    private RoundRectangle2D startIceBtn = new RoundRectangle2D.Double();
    private RoundRectangle2D startFireBtn = new RoundRectangle2D.Double();
    private RoundRectangle2D playAgainBtn = new RoundRectangle2D.Double();
    private RoundRectangle2D switchFactionBtn = new RoundRectangle2D.Double();

    RoundRectangle2D getStartIceBtn() {
        return startIceBtn;
    }

    RoundRectangle2D getStartFireBtn() {
        return startFireBtn;
    }

    RoundRectangle2D getPlayAgainBtn() {
        return playAgainBtn;
    }

    RoundRectangle2D getSwitchFactionBtn() {
        return switchFactionBtn;
    }

    void drawStartOverlay(Graphics2D g, int w, int h, double scale, int hoveredButtonId) {
        g.setColor(new Color(10, 14, 24, 155));
        g.fillRect(0, 0, w, h);

        g.setFont(new Font("SansSerif", Font.BOLD, Math.max(36, (int) (62 * scale))));
        FontMetrics tfm = g.getFontMetrics();
        String title = "ELEMENTAL ARENA";
        int tx = (int) (w / 2.0 - tfm.stringWidth(title) / 2.0);
        int ty = (int) (h * 0.28);
        g.setColor(new Color(0, 0, 0, 190));
        g.drawString(title, tx + 3, ty + 4);
        g.setColor(new Color(255, 224, 122));
        g.drawString(title, tx, ty);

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

    void drawGameOverOverlay(Graphics2D g, int w, int h, double scale, BattleEngine engine,
                             Faction playerFaction, int hoveredButtonId) {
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

    void drawBigChoiceButton(Graphics2D g, RoundRectangle2D rect, String label,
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
