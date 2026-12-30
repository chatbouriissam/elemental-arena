package arena.ui;

import arena.composite.Combatant;
import arena.model.Faction;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.border.Border;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.Map;

/**
 * Displays one fighter's live stats, health bar, state badge, weapon, and bonuses.
 */
public class FighterCardPanel extends JPanel {
    private static final Color CARD_BG = new Color(34, 40, 52);
    private static final Color DEFEATED_BG = new Color(45, 45, 50);
    private static final Color TEXT_LIGHT = new Color(236, 240, 246);
    private static final Color TEXT_MUTED = new Color(172, 182, 198);
    private static final Color SELECTED_BORDER = new Color(255, 209, 102);

    private static final Map<String, Color> STATE_COLORS = Map.of(
            "Normal", new Color(72, 168, 120),
            "Burning", new Color(224, 96, 48),
            "Frozen", new Color(78, 166, 224),
            "Defeated", new Color(110, 114, 122)
    );

    private final JLabel nameLabel = new JLabel();
    private final JLabel stateBadge = new JLabel();
    private final JProgressBar hpBar = new JProgressBar();
    private final JLabel statsLabel = new JLabel();
    private final JLabel bonusLabel = new JLabel();
    private final JLabel teamAttackLabel = new JLabel();

    public FighterCardPanel() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(CARD_BG);
        setOpaque(true);
        setPreferredSize(new Dimension(240, 140));

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.X_AXIS));
        header.setOpaque(false);
        header.setAlignmentX(Component.LEFT_ALIGNMENT);

        nameLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        nameLabel.setForeground(TEXT_LIGHT);

        stateBadge.setFont(new Font("SansSerif", Font.BOLD, 11));
        stateBadge.setForeground(Color.WHITE);
        stateBadge.setOpaque(true);
        stateBadge.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));

        header.add(nameLabel);
        header.add(Box.createHorizontalGlue());
        header.add(stateBadge);

        hpBar.setStringPainted(true);
        hpBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        hpBar.setFont(new Font("SansSerif", Font.BOLD, 11));
        hpBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));

        statsLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        statsLabel.setForeground(TEXT_MUTED);
        statsLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        bonusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        bonusLabel.setForeground(TEXT_LIGHT);
        bonusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        teamAttackLabel.setFont(new Font("SansSerif", Font.ITALIC, 11));
        teamAttackLabel.setForeground(TEXT_MUTED);
        teamAttackLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        add(header);
        add(Box.createVerticalStrut(8));
        add(hpBar);
        add(Box.createVerticalStrut(8));
        add(statsLabel);
        add(Box.createVerticalStrut(4));
        add(bonusLabel);
        add(Box.createVerticalStrut(4));
        add(teamAttackLabel);

        setBorder(buildCardBorder(new Color(70, 82, 102), 2));
    }

    public void update(Combatant fighter, boolean selected) {
        nameLabel.setText(fighter.getName());

        String stateName = fighter.getStateName();
        String badgeText = fighter.isFreezeImmune() ? stateName + " (Thawed)" : stateName;
        stateBadge.setText(badgeText);
        stateBadge.setBackground(STATE_COLORS.getOrDefault(stateName, new Color(110, 114, 122)));

        hpBar.setMaximum(fighter.getMaxHp());
        hpBar.setValue(fighter.getHp());
        hpBar.setString(fighter.getHp() + " / " + fighter.getMaxHp() + " HP");
        hpBar.setForeground(fighter.isAlive()
                ? (fighter.getFaction() == Faction.FIRE ? new Color(224, 96, 48) : new Color(68, 158, 224))
                : new Color(90, 94, 100));

        String weaponName = fighter.getWeapon() != null ? fighter.getWeapon().getName() : "None";
        statsLabel.setText("ATK: " + fighter.getAttack() + "  |  Weapon: " + weaponName);
        bonusLabel.setText("Bonuses: " + fighter.getBonusSummary());
        teamAttackLabel.setText("Team Attack: " + (fighter.hasUsedTeamAttack() ? "Used" : "Ready"));

        setBackground(fighter.isAlive() ? CARD_BG : DEFEATED_BG);
        Color accent = selected ? SELECTED_BORDER
                : (fighter.getFaction() == Faction.FIRE ? new Color(178, 72, 42) : new Color(56, 126, 180));
        int thickness = selected ? 3 : 2;
        setBorder(buildCardBorder(accent, thickness));
    }

    private Border buildCardBorder(Color color, int thickness) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(color, thickness, true),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)
        );
    }
}
