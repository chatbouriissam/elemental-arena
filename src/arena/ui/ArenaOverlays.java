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
    private RoundRectangle2D easyBtn = new RoundRectangle2D.Double();
    private RoundRectangle2D hardBtn = new RoundRectangle2D.Double();
    private RoundRectangle2D playAgainBtn = new RoundRectangle2D.Double();
    private RoundRectangle2D switchFactionBtn = new RoundRectangle2D.Double();

    private double cachedScale = -1;
    private Font titleFont;
    private Font subtitleFont;
    private Font labelFont;
    private Font diffBtnFont;
    private Font gameOverTitleFont;
    private Font gameOverSubFont;
    private Font bigBtnFont;
    private BasicStroke selectedStroke;
    private BasicStroke normalStroke;
    private BasicStroke hoverBtnStroke;
    private BasicStroke defaultBtnStroke;

    private void ensureFonts(double scale) {
        if (Math.abs(scale - cachedScale) < 0.005) {
            return;
        }
        cachedScale = scale;
        titleFont = new Font("SansSerif", Font.BOLD, Math.max(36, (int) (62 * scale)));
        subtitleFont = new Font("SansSerif", Font.PLAIN, Math.max(15, (int) (21 * scale)));
        labelFont = new Font("SansSerif", Font.BOLD, Math.max(12, (int) (14 * scale)));
        diffBtnFont = new Font("SansSerif", Font.BOLD, Math.max(14, (int) (17 * scale)));
        gameOverTitleFont = new Font("SansSerif", Font.BOLD, Math.max(44, (int) (78 * scale)));
        gameOverSubFont = new Font("SansSerif", Font.PLAIN, Math.max(16, (int) (22 * scale)));
        bigBtnFont = new Font("SansSerif", Font.BOLD, Math.max(16, (int) (22 * scale)));
        selectedStroke = new BasicStroke((float) (3.0 * scale));
        normalStroke = new BasicStroke((float) (1.8 * scale));
        hoverBtnStroke = new BasicStroke((float) (3.5 * scale));
        defaultBtnStroke = new BasicStroke((float) (2.2 * scale));
    }

    RoundRectangle2D getStartIceBtn() {
        return startIceBtn;
    }

    RoundRectangle2D getStartFireBtn() {
        return startFireBtn;
    }

    RoundRectangle2D getEasyBtn() {
        return easyBtn;
    }

    RoundRectangle2D getHardBtn() {
        return hardBtn;
    }

    RoundRectangle2D getPlayAgainBtn() {
        return playAgainBtn;
    }

    RoundRectangle2D getSwitchFactionBtn() {
        return switchFactionBtn;
    }

    void drawStartOverlay(Graphics2D g, int w, int h, double scale, int hoveredButtonId, String difficultyName) {
        ensureFonts(scale);
        g.setColor(new Color(10, 14, 24, 165));
        g.fillRect(0, 0, w, h);

        g.setFont(titleFont);
        FontMetrics tfm = g.getFontMetrics();
        String title = "ELEMENTAL ARENA";
        int tx = (int) (w / 2.0 - tfm.stringWidth(title) / 2.0);
        int ty = (int) (h * 0.25);
        g.setColor(new Color(0, 0, 0, 190));
        g.drawString(title, tx + 3, ty + 4);
        g.setColor(new Color(255, 224, 122));
        g.drawString(title, tx, ty);

        String[] lines = {
                "Lead 2 elemental heroes against the enemy team.",
                "Fire burns enemies over 2 turns. Ice freezes them for 1 turn.",
                "Defeat both enemy heroes to win the arena."
        };
        g.setFont(subtitleFont);
        FontMetrics lfm = g.getFontMetrics();
        g.setColor(new Color(236, 242, 250));
        for (int i = 0; i < lines.length; i++) {
            int lx = (int) (w / 2.0 - lfm.stringWidth(lines[i]) / 2.0);
            g.drawString(lines[i], lx, (int) (h * 0.35 + i * 33 * scale));
        }

        // Difficulty selector row (Easy / Hard).
        double margin = Math.max(16, 24 * scale);
        double diffGap = Math.max(12, 18 * scale);
        double diffW = Math.min(156 * scale, (w - margin * 2 - diffGap) / 2.0);
        double diffH = Math.max(38, 46 * scale);
        double diffY = h * 0.52;
        easyBtn = new RoundRectangle2D.Double(w / 2.0 - diffW - diffGap / 2, diffY, diffW, diffH, 16 * scale, 16 * scale);
        hardBtn = new RoundRectangle2D.Double(w / 2.0 + diffGap / 2, diffY, diffW, diffH, 16 * scale, 16 * scale);

        g.setFont(labelFont);
        FontMetrics dfm = g.getFontMetrics();
        String diffLabel = "Difficulty";
        g.setColor(new Color(200, 212, 230));
        g.drawString(diffLabel, (int) (w / 2.0 - dfm.stringWidth(diffLabel) / 2.0), (int) (diffY - 10 * scale));

        boolean isEasy = "Easy".equalsIgnoreCase(difficultyName);
        boolean isHard = "Hard".equalsIgnoreCase(difficultyName);
        drawDifficultyButton(g, easyBtn, "Easy", isEasy, hoveredButtonId == 6, scale);
        drawDifficultyButton(g, hardBtn, "Hard", isHard, hoveredButtonId == 7, scale);

        // Two bold faction choice buttons clamped inside window bounds.
        double gap = Math.max(18, 36 * scale);
        double bw = Math.min(250 * scale, (w - margin * 2 - gap) / 2.0);
        double bh = Math.max(58, 74 * scale);
        double by = Math.min(h - bh - margin, Math.max(diffY + diffH + 22 * scale, h * 0.65));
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

    private void drawDifficultyButton(Graphics2D g, RoundRectangle2D rect, String label,
                                      boolean selected, boolean hovered, double scale) {
        Color bg = selected
                ? new Color(72, 92, 128, 240)
                : (hovered ? new Color(46, 56, 78, 215) : new Color(22, 28, 42, 195));
        Color border = selected
                ? new Color(255, 220, 108)
                : (hovered ? new Color(196, 212, 236) : new Color(102, 114, 138));
        g.setColor(bg);
        g.fill(rect);
        g.setColor(border);
        g.setStroke(selected ? selectedStroke : normalStroke);
        g.draw(rect);

        g.setFont(diffBtnFont);
        FontMetrics fm = g.getFontMetrics();
        g.setColor(selected ? new Color(255, 240, 180) : new Color(220, 228, 240));
        g.drawString(label,
                (int) (rect.getX() + (rect.getWidth() - fm.stringWidth(label)) / 2.0),
                (int) (rect.getY() + (rect.getHeight() + fm.getAscent() - fm.getDescent()) / 2.0));
    }

    void drawGameOverOverlay(Graphics2D g, int w, int h, double scale, BattleEngine engine,
                             Faction playerFaction, int hoveredButtonId) {
        ensureFonts(scale);
        g.setColor(new Color(8, 12, 22, 206));
        g.fillRect(0, 0, w, h);

        boolean playerWon = engine.getWinner() == engine.getPlayerTeam();
        String title = playerWon ? "VICTORY" : "DEFEAT";
        Color titleColor = playerWon ? new Color(255, 220, 96) : new Color(242, 96, 92);

        g.setFont(gameOverTitleFont);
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
        g.setFont(gameOverSubFont);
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
        g.setStroke(hovered ? hoverBtnStroke : defaultBtnStroke);
        g.draw(r);

        g.setFont(bigBtnFont);
        FontMetrics fm = g.getFontMetrics();
        g.setColor(Color.WHITE);
        g.drawString(label,
                (int) (r.getX() + (r.getWidth() - fm.stringWidth(label)) / 2.0),
                (int) (r.getY() + (r.getHeight() + fm.getAscent() - fm.getDescent()) / 2.0));
    }
}
