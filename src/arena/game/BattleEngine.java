package arena.game;

import arena.composite.Combatant;
import arena.composite.Hero;
import arena.composite.Team;
import arena.decorator.SharpWeaponDecorator;
import arena.decorator.ShieldDecorator;
import arena.factory.FactionFactory;
import arena.factory.FactionRegistry;
import arena.model.ActionType;
import arena.model.Faction;
import arena.model.GameAction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Pure Java game engine for Elemental Arena (no Swing/AWT imports).
 * Manages teams, turns, legal actions, decorator upgrades, Composite team attacks,
 * status ticks, automatic turn skipping, victory checks, and the battle log.
 */
public class BattleEngine {
    private final Random random;
    private Team playerTeam;
    private Team computerTeam;
    private boolean playerTurn;
    private int turnNumber;
    private boolean gameOver;
    private Team winner;
    private final List<String> battleLog = new ArrayList<>();

    public BattleEngine(Faction playerFaction) {
        this(playerFaction, new Random());
    }

    public BattleEngine(Faction playerFaction, Random random) {
        if (random == null) {
            throw new IllegalArgumentException("Random cannot be null.");
        }
        this.random = random;
        startNewMatch(playerFaction);
    }

    /**
     * Deterministic constructor useful for tests and per-starting-order balance simulations.
     */
    public BattleEngine(Faction playerFaction, boolean playerStarts) {
        this.random = new Random();
        startNewMatch(playerFaction, playerStarts);
    }

    /**
     * Returns the concrete Abstract Factory matching the requested faction.
     */
    public static FactionFactory createFactory(Faction faction) {
        return FactionRegistry.getFactory(faction);
    }

    /**
     * Resets the engine, picks the starting team at random using the injected {@link Random},
     * and creates both teams using the Abstract Factory pattern.
     */
    public final void startNewMatch(Faction playerFaction) {
        startNewMatch(playerFaction, random.nextBoolean());
    }

    /**
     * Resets the engine with an explicit starting team and creates both teams using
     * the Abstract Factory pattern.
     */
    public final void startNewMatch(Faction playerFaction, boolean playerStarts) {
        Faction computerFaction = playerFaction.opposite();

        FactionFactory playerFactory = createFactory(playerFaction);
        FactionFactory computerFactory = createFactory(computerFaction);

        this.playerTeam = buildTeam("Player (" + playerFaction.getDisplayName() + ")", playerFactory);
        this.computerTeam = buildTeam("Computer (" + computerFaction.getDisplayName() + ")", computerFactory);
        this.playerTurn = playerStarts;
        this.turnNumber = 1;
        this.gameOver = false;
        this.winner = null;
        this.battleLog.clear();

        log("=== Elemental Arena: " + playerTeam.getName() + " vs " + computerTeam.getName() + " ===");
        log("Starting team: " + (playerStarts ? playerTeam.getName() : computerTeam.getName()));
        beginCurrentTurn();
    }

    private Team buildTeam(String teamName, FactionFactory factory) {
        Team team = new Team(teamName, factory.getFaction());
        team.addMember(factory.createWarrior());
        team.addMember(factory.createMage());
        return team;
    }

    public Team getPlayerTeam() {
        return playerTeam;
    }

    public Team getComputerTeam() {
        return computerTeam;
    }

    public Team getActiveTeam() {
        return playerTurn ? playerTeam : computerTeam;
    }

    public Team getEnemyTeam() {
        return playerTurn ? computerTeam : playerTeam;
    }

    public boolean isPlayerTurn() {
        return playerTurn;
    }

    public int getTurnNumber() {
        return turnNumber;
    }

    public boolean isGameOver() {
        return gameOver;
    }

    public Team getWinner() {
        return winner;
    }

    public List<String> getBattleLog() {
        return Collections.unmodifiableList(battleLog);
    }

    public boolean isActionAllowed(int actorIndex, ActionType type) {
        if (gameOver || type == null) {
            return false;
        }
        Team active = getActiveTeam();
        if (actorIndex < 0 || actorIndex >= active.size()) {
            return false;
        }
        Hero actor = active.getMember(actorIndex);
        if (!actor.isAlive() || !actor.canAct()) {
            return false;
        }
        return switch (type) {
            case SINGLE_ATTACK -> getEnemyTeam().getLivingCount() > 0;
            case TEAM_ATTACK -> actor.getTeamAttackCooldown() == 0 && getEnemyTeam().getLivingCount() > 0;
            case SHARP_WEAPON -> !actor.hasSharpWeapon();
            case SHIELD -> !actor.hasShield();
        };
    }

    public List<GameAction> getLegalActions() {
        List<GameAction> actions = new ArrayList<>();
        if (gameOver) {
            return actions;
        }
        Team active = getActiveTeam();
        List<Integer> enemyLiving = getEnemyTeam().getLivingIndices();

        for (int i = 0; i < active.size(); i++) {
            for (ActionType type : ActionType.values()) {
                if (!isActionAllowed(i, type)) {
                    continue;
                }
                if (type == ActionType.SINGLE_ATTACK) {
                    for (int targetIndex : enemyLiving) {
                        actions.add(GameAction.singleAttack(i, targetIndex));
                    }
                } else {
                    actions.add(new GameAction(i, type, -1));
                }
            }
        }
        return actions;
    }

    /**
     * Executes one validated action for the active team and advances to the next playable turn.
     */
    public void executeAction(GameAction action) {
        if (gameOver) {
            throw new IllegalStateException("The match is already over.");
        }
        if (action == null) {
            throw new IllegalArgumentException("Action cannot be null.");
        }
        if (!isActionAllowed(action.actorIndex(), action.type())) {
            throw new IllegalArgumentException("Action " + action.type()
                    + " is not allowed for fighter index " + action.actorIndex() + ".");
        }

        Team active = getActiveTeam();
        Team enemy = getEnemyTeam();
        Hero actor = active.getMember(action.actorIndex());

        switch (action.type()) {
            case SINGLE_ATTACK:
                performSingleAttack(actor, enemy, action.targetIndex());
                break;
            case TEAM_ATTACK:
                performTeamAttack(actor, enemy);
                break;
            case SHARP_WEAPON:
                active.replaceMember(action.actorIndex(), new SharpWeaponDecorator(actor));
                Hero sharpened = active.getMember(action.actorIndex());
                log(sharpened.getName() + " equips Sharp Weapon! Attack is now " + sharpened.getAttack() + ".");
                break;
            case SHIELD:
                active.replaceMember(action.actorIndex(), new ShieldDecorator(actor));
                Hero shielded = active.getMember(action.actorIndex());
                log(shielded.getName() + " equips Shield! Incoming damage reduced by "
                        + ShieldDecorator.DAMAGE_REDUCTION + ".");
                break;
        }

        finishCurrentTurn();
    }

    private void performSingleAttack(Hero actor, Team enemy, int targetIndex) {
        if (targetIndex < 0 || targetIndex >= enemy.size()) {
            throw new IllegalArgumentException("Invalid target index: " + targetIndex);
        }
        Hero target = enemy.getMember(targetIndex);
        if (!target.isAlive()) {
            throw new IllegalArgumentException("Target " + target.getName() + " is already defeated.");
        }

        int rawDamage = actor.getAttack();
        int actualDamage = target.takeDamage(rawDamage);
        log(actor.getName() + " attacks " + target.getName() + " with " + actor.getWeapon().getName()
                + " for " + actualDamage + " damage (raw " + rawDamage + ").");

        if (!target.isAlive()) {
            log(target.getName() + " is defeated!");
        } else {
            String effectMsg = actor.getWeapon().applySingleAttackEffect(target);
            if (effectMsg != null && !effectMsg.isEmpty()) {
                log(effectMsg);
            }
        }
    }

    private void performTeamAttack(Hero actor, Team enemy) {
        int halfDamage = actor.getAttack() / 2;
        actor.markTeamAttackUsed();

        // Snapshot living enemies solely to report any newly defeated fighters in the log.
        List<Hero> previouslyLiving = new ArrayList<>();
        for (Hero member : enemy.getMembers()) {
            if (member.isAlive()) {
                previouslyLiving.add(member);
            }
        }

        // Composite pattern in action: treat the entire Team as a single Combatant.
        Combatant enemyComposite = enemy;
        int totalActualDamage = enemyComposite.takeDamage(halfDamage);

        log(actor.getName() + " unleashes a Team Attack for " + halfDamage
                + " raw damage per enemy (" + totalActualDamage + " total damage dealt).");

        for (Hero member : previouslyLiving) {
            if (!member.isAlive()) {
                log(member.getName() + " is defeated!");
            }
        }
    }

    private void beginCurrentTurn() {
        int safety = 0;
        while (!gameOver && safety < 4) {
            safety++;
            Team active = getActiveTeam();
            log("--- Turn " + turnNumber + ": " + active.getName() + " ---");

            for (String msg : active.onTurnStart()) {
                log(msg);
            }

            if (checkVictory()) {
                return;
            }

            if (active.canAct()) {
                return;
            }

            log(active.getName() + " has no living fighter able to act — turn skipped!");
            for (String msg : active.onTurnEnd()) {
                log(msg);
            }
            active.tickTeamAttackCooldown();

            if (checkVictory()) {
                return;
            }
            playerTurn = !playerTurn;
            turnNumber++;
        }
        // Extra safety: ensure the active team is never left permanently frozen.
        if (!gameOver && !getActiveTeam().canAct()) {
            getActiveTeam().onTurnEnd();
            getActiveTeam().tickTeamAttackCooldown();
        }
    }

    private void finishCurrentTurn() {
        if (checkVictory()) {
            return;
        }
        Team active = getActiveTeam();
        for (String msg : active.onTurnEnd()) {
            log(msg);
        }
        active.tickTeamAttackCooldown();
        if (checkVictory()) {
            return;
        }
        playerTurn = !playerTurn;
        turnNumber++;
        beginCurrentTurn();
    }

    private boolean checkVictory() {
        if (!playerTeam.isAlive()) {
            gameOver = true;
            winner = computerTeam;
            log("=== " + winner.getName() + " wins the battle! ===");
            return true;
        }
        if (!computerTeam.isAlive()) {
            gameOver = true;
            winner = playerTeam;
            log("=== " + winner.getName() + " wins the battle! ===");
            return true;
        }
        return false;
    }

    private void log(String message) {
        battleLog.add(message);
    }
}
