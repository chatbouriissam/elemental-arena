package arena.ui;

import arena.composite.Combatant;
import arena.composite.Team;
import arena.game.BattleEngine;
import arena.game.ComputerAI;
import arena.model.ActionType;
import arena.model.Faction;
import arena.model.GameAction;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;

/**
 * Main Swing window for Elemental Arena.
 * Connects to {@link BattleEngine} without duplicating game rules in the UI.
 */
public class ElementalArenaFrame extends JFrame {
    private static final Color BG_DARK = new Color(22, 26, 34);
    private static final Color PANEL_DARK = new Color(30, 35, 46);
    private static final Color TEXT_LIGHT = new Color(236, 240, 246);
    private static final Color ACCENT_GOLD = new Color(255, 209, 102);

    private BattleEngine engine;
    private final ComputerAI computerAI = new ComputerAI();
    private Timer computerTurnTimer;

    private int selectedActorIndex = 0;
    private int selectedTargetIndex = 0;

    private final JLabel turnStatusLabel = new JLabel("", SwingConstants.CENTER);
    private final JLabel playerTeamLabel = new JLabel("", SwingConstants.CENTER);
    private final JLabel computerTeamLabel = new JLabel("", SwingConstants.CENTER);

    private final FighterCardPanel[] playerCards = {new FighterCardPanel(), new FighterCardPanel()};
    private final FighterCardPanel[] computerCards = {new FighterCardPanel(), new FighterCardPanel()};

    private final JToggleButton[] actorButtons = {new JToggleButton(), new JToggleButton()};
    private final JToggleButton[] targetButtons = {new JToggleButton(), new JToggleButton()};

    private final JButton singleAttackButton = new JButton("Single Attack");
    private final JButton teamAttackButton = new JButton("Team Attack");
    private final JButton sharpWeaponButton = new JButton("Sharp Weapon (+8 ATK)");
    private final JButton shieldButton = new JButton("Shield (-8 DMG)");
    private final JButton restartButton = new JButton("Restart Match");

    private final JTextArea logArea = new JTextArea();

    public ElementalArenaFrame() {
        super("Elemental Arena — Fire vs Ice");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(920, 680));
        setLayout(new BorderLayout(12, 12));
        getContentPane().setBackground(BG_DARK);

        Faction initialFaction = promptForFaction();
        this.engine = new BattleEngine(initialFaction);

        add(buildHeaderPanel(), BorderLayout.NORTH);
        add(buildCenterPanel(), BorderLayout.CENTER);
        add(buildBottomPanel(), BorderLayout.SOUTH);

        wireEvents();
        refreshUI();
        pack();
        setLocationRelativeTo(null);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            ElementalArenaFrame frame = new ElementalArenaFrame();
            frame.setVisible(true);
        });
    }

    private Faction promptForFaction() {
        String[] options = {"Fire (Burn enemies)", "Ice (Freeze enemies)"};
        int choice = JOptionPane.showOptionDialog(
                this,
                "Choose your faction for Elemental Arena:",
                "Choose Faction",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[0]
        );
        return (choice == 1) ? Faction.ICE : Faction.FIRE;
    }

    private JPanel buildHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout(10, 4));
        header.setBackground(PANEL_DARK);
        header.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        JLabel title = new JLabel("ELEMENTAL ARENA");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(ACCENT_GOLD);

        turnStatusLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        turnStatusLabel.setForeground(TEXT_LIGHT);

        styleActionButton(restartButton, new Color(84, 96, 118));

        header.add(title, BorderLayout.WEST);
        header.add(turnStatusLabel, BorderLayout.CENTER);
        header.add(restartButton, BorderLayout.EAST);
        return header;
    }

    private JPanel buildCenterPanel() {
        JPanel center = new JPanel(new BorderLayout(12, 12));
        center.setOpaque(false);
        center.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));

        JPanel teamsGrid = new JPanel(new GridLayout(1, 2, 20, 0));
        teamsGrid.setOpaque(false);

        teamsGrid.add(buildTeamColumn(playerTeamLabel, playerCards));
        teamsGrid.add(buildTeamColumn(computerTeamLabel, computerCards));

        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        logArea.setBackground(new Color(16, 20, 28));
        logArea.setForeground(new Color(220, 228, 240));
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        logArea.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));

        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setPreferredSize(new Dimension(800, 170));
        logScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(70, 82, 102)),
                "Battle Log",
                0,
                0,
                new Font("SansSerif", Font.BOLD, 12),
                TEXT_LIGHT
        ));
        logScroll.setOpaque(false);
        logScroll.getViewport().setBackground(new Color(16, 20, 28));

        center.add(teamsGrid, BorderLayout.NORTH);
        center.add(logScroll, BorderLayout.CENTER);
        return center;
    }

    private JPanel buildTeamColumn(JLabel headerLabel, FighterCardPanel[] cards) {
        JPanel column = new JPanel();
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        column.setBackground(PANEL_DARK);
        column.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(62, 74, 94), 1, true),
                BorderFactory.createEmptyBorder(10, 12, 12, 12)
        ));

        headerLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        headerLabel.setForeground(TEXT_LIGHT);
        headerLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        column.add(headerLabel);
        column.add(Box.createVerticalStrut(10));
        for (int i = 0; i < cards.length; i++) {
            cards[i].setAlignmentX(Component.CENTER_ALIGNMENT);
            column.add(cards[i]);
            if (i < cards.length - 1) {
                column.add(Box.createVerticalStrut(10));
            }
        }
        return column;
    }

    private JPanel buildBottomPanel() {
        JPanel controls = new JPanel();
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
        controls.setBackground(PANEL_DARK);
        controls.setBorder(BorderFactory.createEmptyBorder(10, 14, 14, 14));

        JPanel selectorRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 4));
        selectorRow.setOpaque(false);

        JLabel actorLabel = new JLabel("1. Your Fighter:");
        actorLabel.setForeground(TEXT_LIGHT);
        actorLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        selectorRow.add(actorLabel);

        ButtonGroup actorGroup = new ButtonGroup();
        for (JToggleButton button : actorButtons) {
            button.setFont(new Font("SansSerif", Font.BOLD, 12));
            actorGroup.add(button);
            selectorRow.add(button);
        }

        selectorRow.add(Box.createHorizontalStrut(20));

        JLabel targetLabel = new JLabel("2. Enemy Target:");
        targetLabel.setForeground(TEXT_LIGHT);
        targetLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        selectorRow.add(targetLabel);

        ButtonGroup targetGroup = new ButtonGroup();
        for (JToggleButton button : targetButtons) {
            button.setFont(new Font("SansSerif", Font.BOLD, 12));
            targetGroup.add(button);
            selectorRow.add(button);
        }

        JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 6));
        actionRow.setOpaque(false);

        styleActionButton(singleAttackButton, new Color(196, 78, 56));
        styleActionButton(teamAttackButton, new Color(186, 120, 42));
        styleActionButton(sharpWeaponButton, new Color(122, 86, 178));
        styleActionButton(shieldButton, new Color(54, 134, 168));

        actionRow.add(singleAttackButton);
        actionRow.add(teamAttackButton);
        actionRow.add(sharpWeaponButton);
        actionRow.add(shieldButton);

        controls.add(selectorRow);
        controls.add(Box.createVerticalStrut(4));
        controls.add(actionRow);
        return controls;
    }

    private void styleActionButton(JButton button, Color bg) {
        button.setBackground(bg);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setFont(new Font("SansSerif", Font.BOLD, 13));
        button.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
    }

    private void wireEvents() {
        for (int i = 0; i < 2; i++) {
            final int index = i;
            actorButtons[i].addActionListener(e -> {
                selectedActorIndex = index;
                refreshUI();
            });
            targetButtons[i].addActionListener(e -> {
                selectedTargetIndex = index;
                refreshUI();
            });
        }

        singleAttackButton.addActionListener(e ->
                onPlayerAction(GameAction.singleAttack(selectedActorIndex, selectedTargetIndex)));
        teamAttackButton.addActionListener(e ->
                onPlayerAction(GameAction.teamAttack(selectedActorIndex)));
        sharpWeaponButton.addActionListener(e ->
                onPlayerAction(GameAction.sharpWeapon(selectedActorIndex)));
        shieldButton.addActionListener(e ->
                onPlayerAction(GameAction.shield(selectedActorIndex)));

        restartButton.addActionListener(e -> restartMatch());
    }

    private void onPlayerAction(GameAction action) {
        if (engine.isGameOver() || !engine.isPlayerTurn()) {
            return;
        }
        engine.executeAction(action);
        refreshUI();
        scheduleComputerTurnIfNeeded();
    }

    private void scheduleComputerTurnIfNeeded() {
        stopComputerTimer();
        if (engine.isGameOver() || engine.isPlayerTurn()) {
            return;
        }
        computerTurnTimer = new Timer(550, e -> {
            computerTurnTimer.stop();
            if (!engine.isGameOver() && !engine.isPlayerTurn()) {
                GameAction aiAction = computerAI.chooseAction(engine);
                engine.executeAction(aiAction);
                refreshUI();
                // Handle the rare case where the player's team was skipped so AI gets another turn.
                scheduleComputerTurnIfNeeded();
            }
        });
        computerTurnTimer.setRepeats(false);
        computerTurnTimer.start();
    }

    private void stopComputerTimer() {
        if (computerTurnTimer != null && computerTurnTimer.isRunning()) {
            computerTurnTimer.stop();
        }
    }

    private void restartMatch() {
        stopComputerTimer();
        Faction faction = promptForFaction();
        engine.startNewMatch(faction);
        selectedActorIndex = 0;
        selectedTargetIndex = 0;
        refreshUI();
    }

    private void refreshUI() {
        Team playerTeam = engine.getPlayerTeam();
        Team computerTeam = engine.getComputerTeam();

        ensureValidSelections(playerTeam, computerTeam);

        playerTeamLabel.setText(playerTeam.getName() + " — " + playerTeam.getHp() + "/" + playerTeam.getMaxHp() + " HP");
        computerTeamLabel.setText(computerTeam.getName() + " — " + computerTeam.getHp() + "/" + computerTeam.getMaxHp() + " HP");

        for (int i = 0; i < 2; i++) {
            Combatant p = playerTeam.getMember(i);
            Combatant c = computerTeam.getMember(i);
            playerCards[i].update(p, engine.isPlayerTurn() && !engine.isGameOver() && i == selectedActorIndex);
            computerCards[i].update(c, engine.isPlayerTurn() && !engine.isGameOver() && i == selectedTargetIndex);

            actorButtons[i].setText(p.getName() + (p.canAct() ? "" : " [" + p.getStateName() + "]"));
            actorButtons[i].setEnabled(!engine.isGameOver() && engine.isPlayerTurn() && p.isAlive() && p.canAct());
            actorButtons[i].setSelected(i == selectedActorIndex && actorButtons[i].isEnabled());

            targetButtons[i].setText(c.getName() + (c.isAlive() ? "" : " [Defeated]"));
            targetButtons[i].setEnabled(!engine.isGameOver() && engine.isPlayerTurn() && c.isAlive());
            targetButtons[i].setSelected(i == selectedTargetIndex && targetButtons[i].isEnabled());
        }

        if (engine.isGameOver()) {
            turnStatusLabel.setText("Winner: " + engine.getWinner().getName() + "!");
            turnStatusLabel.setForeground(ACCENT_GOLD);
        } else if (engine.isPlayerTurn()) {
            turnStatusLabel.setText("Turn " + engine.getTurnNumber() + " — Your Turn (" + playerTeam.getFaction() + ")");
            turnStatusLabel.setForeground(TEXT_LIGHT);
        } else {
            turnStatusLabel.setText("Turn " + engine.getTurnNumber() + " — Computer is thinking...");
            turnStatusLabel.setForeground(new Color(180, 200, 230));
        }

        boolean canActNow = !engine.isGameOver() && engine.isPlayerTurn();
        singleAttackButton.setEnabled(canActNow && engine.isActionAllowed(selectedActorIndex, ActionType.SINGLE_ATTACK));
        teamAttackButton.setEnabled(canActNow && engine.isActionAllowed(selectedActorIndex, ActionType.TEAM_ATTACK));
        sharpWeaponButton.setEnabled(canActNow && engine.isActionAllowed(selectedActorIndex, ActionType.SHARP_WEAPON));
        shieldButton.setEnabled(canActNow && engine.isActionAllowed(selectedActorIndex, ActionType.SHIELD));

        List<String> lines = engine.getBattleLog();
        StringBuilder sb = new StringBuilder();
        for (String line : lines) {
            sb.append(line).append('\n');
        }
        logArea.setText(sb.toString());
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    private void ensureValidSelections(Team playerTeam, Team computerTeam) {
        if (!playerTeam.getMember(selectedActorIndex).isAlive()
                || !playerTeam.getMember(selectedActorIndex).canAct()) {
            for (int i = 0; i < playerTeam.size(); i++) {
                Combatant member = playerTeam.getMember(i);
                if (member.isAlive() && member.canAct()) {
                    selectedActorIndex = i;
                    break;
                }
            }
        }
        if (!computerTeam.getMember(selectedTargetIndex).isAlive()) {
            for (int i = 0; i < computerTeam.size(); i++) {
                if (computerTeam.getMember(i).isAlive()) {
                    selectedTargetIndex = i;
                    break;
                }
            }
        }
    }
}
