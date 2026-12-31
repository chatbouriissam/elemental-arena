package arena.game;

import arena.composite.Hero;
import arena.composite.Team;
import arena.model.ActionType;
import arena.model.Faction;
import arena.model.GameAction;
import arena.strategy.AIStrategy;
import arena.strategy.RandomStrategy;
import arena.strategy.TacticalStrategy;

import java.util.List;
import java.util.Scanner;

/**
 * Plain console mode for playing Elemental Arena without Swing.
 */
public class ConsoleGame {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        System.out.println("=== ELEMENTAL ARENA (Console Mode) ===");

        Faction playerFaction = askFaction(scanner);
        if (playerFaction == null) {
            cleanExit(scanner);
            return;
        }
        AIStrategy strategy = askDifficulty(scanner);
        if (strategy == null) {
            cleanExit(scanner);
            return;
        }
        System.out.println("Difficulty: " + strategy.getName());
        BattleEngine engine = new BattleEngine(playerFaction);
        ComputerAI ai = new ComputerAI(strategy);

        int printedLogCount = printNewLogLines(engine, 0);

        while (!engine.isGameOver()) {
            printTeams(engine);
            if (engine.isPlayerTurn()) {
                GameAction action = askPlayerAction(scanner, engine);
                if (action == null) {
                    cleanExit(scanner);
                    return;
                }
                engine.executeAction(action);
            } else {
                GameAction aiAction = ai.chooseAction(engine);
                engine.executeAction(aiAction);
            }
            printedLogCount = printNewLogLines(engine, printedLogCount);
        }

        printTeams(engine);
        System.out.println("Winner: " + engine.getWinner().getName());
        scanner.close();
    }

    private static void cleanExit(Scanner scanner) {
        System.out.println("\nInput closed. Exiting Elemental Arena.");
        scanner.close();
    }

    private static String readLine(Scanner scanner) {
        if (!scanner.hasNextLine()) {
            return null;
        }
        return scanner.nextLine().trim();
    }

    private static Faction askFaction(Scanner scanner) {
        while (true) {
            System.out.print("Choose your faction (1 = Fire, 2 = Ice): ");
            String input = readLine(scanner);
            if (input == null) {
                return null;
            }
            if ("1".equals(input) || "fire".equalsIgnoreCase(input)) {
                return Faction.FIRE;
            }
            if ("2".equals(input) || "ice".equalsIgnoreCase(input)) {
                return Faction.ICE;
            }
            System.out.println("Invalid choice. Enter 1 or 2.");
        }
    }

    private static AIStrategy askDifficulty(Scanner scanner) {
        while (true) {
            System.out.print("Choose difficulty (1 = Easy, 2 = Hard): ");
            String input = readLine(scanner);
            if (input == null) {
                return null;
            }
            if ("1".equals(input) || "easy".equalsIgnoreCase(input)) {
                return new RandomStrategy();
            }
            if ("2".equals(input) || "hard".equalsIgnoreCase(input)) {
                return new TacticalStrategy();
            }
            System.out.println("Invalid choice. Enter 1 or 2.");
        }
    }

    private static GameAction askPlayerAction(Scanner scanner, BattleEngine engine) {
        Team playerTeam = engine.getPlayerTeam();
        Team enemyTeam = engine.getEnemyTeam();

        Integer actorIndex = askActor(scanner, playerTeam);
        if (actorIndex == null) {
            return null;
        }
        Hero actor = playerTeam.getMember(actorIndex);

        while (true) {
            System.out.println("Actions for " + actor.getName() + ":");
            System.out.println("  1. Single Attack (" + actor.getAttack() + " DMG + element effect)");
            int stormCd = actor.getTeamAttackCooldown();
            String stormStatus = stormCd == 0 ? "" : " [Recharges in " + stormCd + " turn" + (stormCd == 1 ? "" : "s") + "]";
            System.out.println("  2. Team Attack (" + (actor.getAttack() / 2) + " DMG to all enemies)" + stormStatus);
            System.out.println("  3. Sharp Weapon (+8 ATK)" + (actor.hasSharpWeapon() ? " [EQUIPPED]" : ""));
            System.out.println("  4. Shield (-8 DMG)" + (actor.hasShield() ? " [EQUIPPED]" : ""));
            System.out.print("Choose action (1-4): ");
            String choice = readLine(scanner);
            if (choice == null) {
                return null;
            }

            if ("1".equals(choice) && engine.isActionAllowed(actorIndex, ActionType.SINGLE_ATTACK)) {
                Integer targetIndex = askTarget(scanner, enemyTeam);
                if (targetIndex == null) {
                    return null;
                }
                return GameAction.singleAttack(actorIndex, targetIndex);
            }
            if ("2".equals(choice) && engine.isActionAllowed(actorIndex, ActionType.TEAM_ATTACK)) {
                return GameAction.teamAttack(actorIndex);
            }
            if ("3".equals(choice) && engine.isActionAllowed(actorIndex, ActionType.SHARP_WEAPON)) {
                return GameAction.sharpWeapon(actorIndex);
            }
            if ("4".equals(choice) && engine.isActionAllowed(actorIndex, ActionType.SHIELD)) {
                return GameAction.shield(actorIndex);
            }
            System.out.println("That action is not available. Please choose another.");
        }
    }

    private static Integer askActor(Scanner scanner, Team team) {
        while (true) {
            System.out.println("Choose a fighter:");
            for (int i = 0; i < team.size(); i++) {
                Hero member = team.getMember(i);
                String status = member.isAlive()
                        ? (member.canAct() ? "Ready" : member.getStateName() + " - cannot act")
                        : "Defeated";
                System.out.println("  " + (i + 1) + ". " + member.getName() + " [" + status + "]");
            }
            System.out.print("Fighter number: ");
            String input = readLine(scanner);
            if (input == null) {
                return null;
            }
            try {
                int index = Integer.parseInt(input) - 1;
                if (index >= 0 && index < team.size()) {
                    Hero member = team.getMember(index);
                    if (member.isAlive() && member.canAct()) {
                        return index;
                    }
                }
            } catch (NumberFormatException ignored) {
                // Fall through to retry message.
            }
            System.out.println("Please select a living fighter that can act.");
        }
    }

    private static Integer askTarget(Scanner scanner, Team enemyTeam) {
        while (true) {
            System.out.println("Choose an enemy target:");
            for (int i = 0; i < enemyTeam.size(); i++) {
                Hero member = enemyTeam.getMember(i);
                if (member.isAlive()) {
                    System.out.println("  " + (i + 1) + ". " + member.getName()
                            + " (" + member.getHp() + "/" + member.getMaxHp() + " HP)");
                }
            }
            System.out.print("Target number: ");
            String input = readLine(scanner);
            if (input == null) {
                return null;
            }
            try {
                int index = Integer.parseInt(input) - 1;
                if (index >= 0 && index < enemyTeam.size() && enemyTeam.getMember(index).isAlive()) {
                    return index;
                }
            } catch (NumberFormatException ignored) {
                // Fall through to retry message.
            }
            System.out.println("Please select a living enemy.");
        }
    }

    private static void printTeams(BattleEngine engine) {
        System.out.println();
        printTeam(engine.getPlayerTeam());
        printTeam(engine.getComputerTeam());
        System.out.println();
    }

    private static void printTeam(Team team) {
        System.out.println(team.getName() + " [" + team.getLivingSummary() + "]");
        for (int i = 0; i < team.size(); i++) {
            Hero m = team.getMember(i);
            System.out.println("  - " + m.getName() + ": " + m.getHp() + "/" + m.getMaxHp()
                    + " HP | " + m.getAttack() + " ATK | State: " + m.getStateName()
                    + " | Bonuses: " + m.getBonusSummary());
        }
    }

    private static int printNewLogLines(BattleEngine engine, int fromIndex) {
        List<String> log = engine.getBattleLog();
        for (int i = fromIndex; i < log.size(); i++) {
            System.out.println(log.get(i));
        }
        return log.size();
    }
}
