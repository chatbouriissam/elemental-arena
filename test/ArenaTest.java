import arena.composite.Combatant;
import arena.composite.Fighter;
import arena.composite.Team;
import arena.decorator.SharpWeaponDecorator;
import arena.decorator.ShieldDecorator;
import arena.factory.FactionFactory;
import arena.factory.FireFactory;
import arena.factory.IceFactory;
import arena.game.BattleEngine;
import arena.game.ComputerAI;
import arena.model.ActionType;
import arena.model.Faction;
import arena.model.FighterRole;
import arena.model.GameAction;
import arena.state.BurningState;
import arena.state.FrozenState;
import arena.state.NormalState;

import java.util.Random;

/**
 * Plain Java test suite for Elemental Arena (no external libraries).
 * Covers all four design patterns, every game rule, and simulates 100 full matches.
 */
public class ArenaTest {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("Running Elemental Arena tests...");

        testAbstractFactory();
        testCompositeTeamDamage();
        testStateNormalAndBurn();
        testStateFreezeAndThawImmunity();
        testSingleStateAtATime();
        testDecoratorStackingAndLimits();
        testDecoratorSurvivesStateChangesAndDamage();
        testShieldAbsorbsBurnThroughOuterDecorator();
        testEngineFactionChoiceAndSingleAttack();
        testEngineTeamAttackRules();
        testEngineBonusOncePerFighter();
        testEngineSkipsTurnWhenNoFighterCanAct();
        testEngineVictoryAndGameOverGuard();
        testSimulate100FullMatches();

        System.out.println();
        System.out.println("Test summary: " + passed + " passed, " + failed + " failed.");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testAbstractFactory() {
        FactionFactory fire = new FireFactory();
        Fighter fw = fire.createWarrior();
        Fighter fm = fire.createMage();

        checkEquals(Faction.FIRE, fire.getFaction(), "FireFactory faction");
        checkEquals(120, fw.getMaxHp(), "Fire Warrior max HP");
        checkEquals(20, fw.getAttack(), "Fire Warrior attack");
        checkEquals(Faction.FIRE, fw.getWeapon().getFaction(), "Fire Warrior weapon faction");
        checkEquals(90, fm.getMaxHp(), "Fire Mage max HP");
        checkEquals(28, fm.getAttack(), "Fire Mage attack");
        checkEquals(Faction.FIRE, fm.getWeapon().getFaction(), "Fire Mage weapon faction");

        FactionFactory ice = new IceFactory();
        Fighter iw = ice.createWarrior();
        Fighter im = ice.createMage();

        checkEquals(Faction.ICE, ice.getFaction(), "IceFactory faction");
        checkEquals(120, iw.getMaxHp(), "Ice Warrior max HP");
        checkEquals(20, iw.getAttack(), "Ice Warrior attack");
        checkEquals(Faction.ICE, iw.getWeapon().getFaction(), "Ice Warrior weapon faction");
        checkEquals(90, im.getMaxHp(), "Ice Mage max HP");
        checkEquals(28, im.getAttack(), "Ice Mage attack");
        checkEquals(Faction.ICE, im.getWeapon().getFaction(), "Ice Mage weapon faction");
    }

    private static void testCompositeTeamDamage() {
        FactionFactory ice = new IceFactory();
        Team team = new Team("Ice Team", Faction.ICE);
        team.addMember(ice.createWarrior());
        team.addMember(ice.createMage());

        Combatant composite = team;
        checkEquals(210, composite.getHp(), "Team combined HP (120 + 90)");
        checkEquals(48, composite.getAttack(), "Team combined ATK (20 + 28)");
        check(composite.isAlive(), "Team should start alive");
        check(composite.canAct(), "Team should be able to act");

        int dealt = composite.takeDamage(10);
        checkEquals(20, dealt, "Team damage should hit both living fighters (10 each)");
        checkEquals(110, team.getMember(0).getHp(), "Warrior HP after team hit");
        checkEquals(80, team.getMember(1).getHp(), "Mage HP after team hit");

        // Defeat mage, then hit team again.
        team.getMember(1).takeDamage(80);
        check(!team.getMember(1).isAlive(), "Mage should be defeated");
        int dealtAfterKo = composite.takeDamage(15);
        checkEquals(15, dealtAfterKo, "Damage on team should only hit remaining living fighter");
        checkEquals(95, team.getMember(0).getHp(), "Warrior HP after second team hit");
        checkEquals(0, team.getMember(1).getHp(), "Defeated mage HP stays 0");
        check(composite.isAlive(), "Team stays alive with one living fighter");
    }

    private static void testStateNormalAndBurn() {
        Fighter f = new IceFactory().createWarrior();
        check(f.getState() instanceof NormalState, "Fighter starts in NormalState");
        check(f.canAct(), "Normal fighter can act");

        f.applyBurn();
        check(f.getState() instanceof BurningState, "applyBurn sets BurningState");
        checkEquals("Burning", f.getStateName(), "State name should be Burning");
        check(f.canAct(), "Burning fighter can still act");

        f.onTurnStart();
        checkEquals(114, f.getHp(), "Burn turn 1 deals 6 damage (120 -> 114)");
        check(f.getState() instanceof BurningState, "Still burning after first tick");

        f.onTurnStart();
        checkEquals(108, f.getHp(), "Burn turn 2 deals 6 damage (114 -> 108)");
        check(f.getState() instanceof NormalState, "Returns to NormalState after 2 burn ticks");

        f.onTurnStart();
        checkEquals(108, f.getHp(), "No extra burn damage after returning to NormalState");
    }

    private static void testStateFreezeAndThawImmunity() {
        Fighter f = new FireFactory().createWarrior();

        f.applyFreeze();
        check(f.getState() instanceof FrozenState, "applyFreeze sets FrozenState");
        check(!f.canAct(), "Frozen fighter cannot act");

        // During its team's next turn it skips acting, then thaws at turn end.
        f.onTurnStart();
        check(!f.canAct(), "Still cannot act during the frozen turn");
        f.onTurnEnd();
        check(f.getState() instanceof NormalState, "Thaws to NormalState at turn end");
        check(f.canAct(), "Can act after thawing");
        check(f.isFreezeImmune(), "Has freeze immunity right after thawing");

        // Enemy tries to freeze immediately after thawing.
        f.applyFreeze();
        check(f.getState() instanceof NormalState, "Cannot be frozen again right after thawing");

        // After completing one normal turn, immunity clears.
        f.onTurnEnd();
        check(!f.isFreezeImmune(), "Freeze immunity wears off after a normal turn");

        f.applyFreeze();
        check(f.getState() instanceof FrozenState, "Can be frozen again once immunity wears off");
    }

    private static void testSingleStateAtATime() {
        Fighter f = new IceFactory().createWarrior();

        f.applyBurn();
        checkEquals("Burning", f.getStateName(), "State is Burning");
        f.applyFreeze();
        checkEquals("Frozen", f.getStateName(), "Freeze replaces Burning (one state at a time)");
        f.applyBurn();
        checkEquals("Burning", f.getStateName(), "Burn replaces Frozen (one state at a time)");
    }

    private static void testDecoratorStackingAndLimits() {
        Combatant base = new FireFactory().createWarrior(); // 120 HP, 20 ATK
        Combatant sharp = new SharpWeaponDecorator(base);
        checkEquals(28, sharp.getAttack(), "Sharp Weapon adds +8 ATK");
        check(sharp.hasSharpWeapon(), "Sharp Weapon flag is true");
        check(!sharp.hasShield(), "Shield flag is still false");

        boolean duplicateSharpBlocked = false;
        try {
            new SharpWeaponDecorator(sharp);
        } catch (IllegalStateException ex) {
            duplicateSharpBlocked = true;
        }
        check(duplicateSharpBlocked, "Second Sharp Weapon on same fighter is rejected");

        Combatant both = new ShieldDecorator(sharp);
        checkEquals(28, both.getAttack(), "Attack bonus remains after adding Shield");
        check(both.hasSharpWeapon(), "Sharp Weapon flag preserved under Shield");
        check(both.hasShield(), "Shield flag is true");

        int taken = both.takeDamage(20);
        checkEquals(12, taken, "Shield reduces 20 damage to 12");
        checkEquals(108, both.getHp(), "HP reflects reduced damage");

        int tinyHit = both.takeDamage(5);
        checkEquals(0, tinyHit, "Shield clamps reduced damage to minimum 0");
        checkEquals(108, both.getHp(), "HP unchanged when damage is fully blocked");

        boolean duplicateShieldBlocked = false;
        try {
            new ShieldDecorator(both);
        } catch (IllegalStateException ex) {
            duplicateShieldBlocked = true;
        }
        check(duplicateShieldBlocked, "Second Shield on same fighter is rejected");

        // Verify reverse stacking order works identically.
        Combatant reverse = new SharpWeaponDecorator(new ShieldDecorator(new IceFactory().createMage()));
        checkEquals(36, reverse.getAttack(), "Reverse stacking: Mage ATK 28 + 8 = 36");
        checkEquals(12, reverse.takeDamage(20), "Reverse stacking: 20 - 8 = 12 DMG");
    }

    private static void testDecoratorSurvivesStateChangesAndDamage() {
        Combatant fighter = new ShieldDecorator(new SharpWeaponDecorator(new FireFactory().createMage()));
        checkEquals(36, fighter.getAttack(), "Initial decorated Mage ATK");

        fighter.takeDamage(20); // reduced to 12 -> 78 HP
        checkEquals(78, fighter.getHp(), "HP after damage with Shield");

        fighter.applyFreeze();
        checkEquals("Frozen", fighter.getStateName(), "State transitions to Frozen");
        checkEquals(36, fighter.getAttack(), "ATK bonus survives Freeze");
        check(fighter.hasShield() && fighter.hasSharpWeapon(), "Both bonuses survive Freeze");

        fighter.onTurnEnd(); // thaw to Normal
        checkEquals("Normal", fighter.getStateName(), "State returns to Normal");
        checkEquals(36, fighter.getAttack(), "ATK bonus survives thawing");
        checkEquals(12, fighter.takeDamage(20), "Shield still reduces damage after thawing");
    }

    private static void testShieldAbsorbsBurnThroughOuterDecorator() {
        Combatant shielded = new ShieldDecorator(new IceFactory().createWarrior());
        shielded.applyBurn();
        checkEquals("Burning", shielded.getStateName(), "Shielded fighter enters Burning state");

        shielded.onTurnStart();
        checkEquals(120, shielded.getHp(), "Shield reduces 6 burn damage to 0 via outer self reference");

        shielded.onTurnStart();
        checkEquals(120, shielded.getHp(), "Second burn tick also absorbed by Shield");
        checkEquals("Normal", shielded.getStateName(), "Returns to Normal after 2 ticks");
    }

    private static void testEngineFactionChoiceAndSingleAttack() {
        BattleEngine fireEngine = new BattleEngine(Faction.FIRE);
        checkEquals(Faction.FIRE, fireEngine.getPlayerTeam().getFaction(), "Player gets Fire");
        checkEquals(Faction.ICE, fireEngine.getComputerTeam().getFaction(), "Computer gets Ice");

        // Fire Warrior single-attacks Ice Warrior (20 dmg + Burn).
        fireEngine.executeAction(GameAction.singleAttack(0, 0));
        Combatant iceWarrior = fireEngine.getComputerTeam().getMember(0);
        // At start of Ice's turn, Burn immediately ticks 6 damage!
        checkEquals(94, iceWarrior.getHp(), "Ice Warrior takes 20 hit + 6 burn tick at start of turn");
        checkEquals("Burning", iceWarrior.getStateName(), "Ice Warrior is Burning");

        BattleEngine iceEngine = new BattleEngine(Faction.ICE);
        checkEquals(Faction.ICE, iceEngine.getPlayerTeam().getFaction(), "Player gets Ice");
        checkEquals(Faction.FIRE, iceEngine.getComputerTeam().getFaction(), "Computer gets Fire");

        // Ice Mage single-attacks Fire Warrior (28 dmg + Freeze).
        iceEngine.executeAction(GameAction.singleAttack(1, 0));
        Combatant fireWarrior = iceEngine.getComputerTeam().getMember(0);
        checkEquals(92, fireWarrior.getHp(), "Fire Warrior takes 28 damage from Ice Mage");
        checkEquals("Frozen", fireWarrior.getStateName(), "Fire Warrior is Frozen on Fire's turn");
        check(!fireWarrior.canAct(), "Frozen Fire Warrior cannot act");
    }

    private static void testEngineTeamAttackRules() {
        BattleEngine engine = new BattleEngine(Faction.FIRE);
        // Fire Mage (28 ATK) uses team attack -> 14 dmg each, no burn.
        engine.executeAction(GameAction.teamAttack(1));

        Combatant iceWarrior = engine.getComputerTeam().getMember(0);
        Combatant iceMage = engine.getComputerTeam().getMember(1);
        checkEquals(106, iceWarrior.getHp(), "Ice Warrior takes half Mage ATK (14)");
        checkEquals(76, iceMage.getHp(), "Ice Mage takes half Mage ATK (14)");
        checkEquals("Normal", iceWarrior.getStateName(), "Team attack does not burn Ice Warrior");
        checkEquals("Normal", iceMage.getStateName(), "Team attack does not burn Ice Mage");
        check(engine.getPlayerTeam().getMember(1).hasUsedTeamAttack(), "Fire Mage team attack marked used");
        check(!engine.getPlayerTeam().getMember(0).hasUsedTeamAttack(), "Fire Warrior can still use team attack");

        // Computer takes a turn (Shield on Warrior), then Fire tries Mage team attack again.
        engine.executeAction(GameAction.shield(0));
        check(!engine.isActionAllowed(1, ActionType.TEAM_ATTACK), "Mage cannot use Team Attack twice");
        check(engine.isActionAllowed(0, ActionType.TEAM_ATTACK), "Warrior can still use Team Attack");
    }

    private static void testEngineBonusOncePerFighter() {
        BattleEngine engine = new BattleEngine(Faction.FIRE);
        engine.executeAction(GameAction.sharpWeapon(0)); // Player turn 1
        engine.executeAction(GameAction.shield(0));      // Computer turn 2
        check(!engine.isActionAllowed(0, ActionType.SHARP_WEAPON), "Cannot equip Sharp Weapon twice");
        check(engine.isActionAllowed(0, ActionType.SHIELD), "Can still stack Shield on same fighter");

        engine.executeAction(GameAction.shield(0));      // Player turn 3
        Combatant playerWarrior = engine.getPlayerTeam().getMember(0);
        check(playerWarrior.hasSharpWeapon() && playerWarrior.hasShield(), "Both bonuses equipped");
        checkEquals(28, playerWarrior.getAttack(), "Decorated Warrior has 28 ATK in BattleEngine");
        check(!engine.isActionAllowed(0, ActionType.SHIELD), "Cannot equip Shield twice");
    }

    private static void testEngineSkipsTurnWhenNoFighterCanAct() {
        BattleEngine engine = new BattleEngine(Faction.ICE);
        // Knock out Fire Warrior directly to isolate the last-living-fighter freeze case.
        engine.getComputerTeam().getMember(0).takeDamage(FighterRole.WARRIOR.getMaxHp());
        check(!engine.getComputerTeam().getMember(0).isAlive(), "Fire Warrior defeated for setup");

        // Ice Warrior freezes the last living enemy (Fire Mage).
        engine.executeAction(GameAction.singleAttack(0, 1));

        // Fire's turn should be auto-skipped and control returned to Ice.
        check(engine.isPlayerTurn(), "Turn returns to Ice after Fire's turn is skipped");
        checkEquals(3, engine.getTurnNumber(), "Turn counter advanced past skipped turn 2 to turn 3");
        checkEquals("Normal", engine.getComputerTeam().getMember(1).getStateName(), "Fire Mage thawed");
        check(engine.getComputerTeam().getMember(1).isFreezeImmune(), "Fire Mage has thaw immunity");

        boolean loggedSkip = engine.getBattleLog().stream().anyMatch(line -> line.contains("turn skipped"));
        check(loggedSkip, "Battle log records the skipped turn");
    }

    private static void testEngineVictoryAndGameOverGuard() {
        BattleEngine engine = new BattleEngine(Faction.FIRE);
        // Reduce both enemies to 1 HP to verify normal finish triggers game over.
        engine.getComputerTeam().getMember(0).takeDamage(119);
        engine.getComputerTeam().getMember(1).takeDamage(89);

        engine.executeAction(GameAction.teamAttack(0)); // finishes both enemies via Composite!
        check(engine.isGameOver(), "Match ends when all enemies are defeated");
        checkEquals(engine.getPlayerTeam(), engine.getWinner(), "Player team wins");

        boolean blocked = false;
        try {
            engine.executeAction(GameAction.singleAttack(0, 0));
        } catch (IllegalStateException ex) {
            blocked = true;
        }
        check(blocked, "Actions after game over are rejected");
    }

    private static void testSimulate100FullMatches() {
        final int totalMatches = 100;
        final int maxTurnsPerMatch = 200;
        Random rng = new Random(42L);
        ComputerAI ai = new ComputerAI(rng);

        int fireWins = 0;
        int iceWins = 0;
        int completed = 0;
        int minTurns = Integer.MAX_VALUE;
        int maxTurns = 0;
        int totalTurns = 0;
        int skippedEvents = 0;

        for (int match = 0; match < totalMatches; match++) {
            Faction firstFaction = (match % 2 == 0) ? Faction.FIRE : Faction.ICE;
            BattleEngine engine = new BattleEngine(firstFaction);

            int safety = 0;
            while (!engine.isGameOver() && safety < maxTurnsPerMatch) {
                GameAction action = ai.chooseAction(engine);
                engine.executeAction(action);
                safety++;
            }

            if (engine.isGameOver() && engine.getWinner() != null) {
                completed++;
                int turns = engine.getTurnNumber();
                minTurns = Math.min(minTurns, turns);
                maxTurns = Math.max(maxTurns, turns);
                totalTurns += turns;

                if (engine.getWinner().getFaction() == Faction.FIRE) {
                    fireWins++;
                } else {
                    iceWins++;
                }
                for (String line : engine.getBattleLog()) {
                    if (line.contains("turn skipped")) {
                        skippedEvents++;
                    }
                }
            }
        }

        checkEquals(totalMatches, completed, "All 100 simulated matches finished");
        double avgTurns = completed > 0 ? (double) totalTurns / completed : 0.0;
        System.out.printf(
                "Simulation (100 matches): %d completed | Fire wins: %d | Ice wins: %d | Turns min/avg/max: %d/%.1f/%d | Skipped turns: %d%n",
                completed, fireWins, iceWins, minTurns, avgTurns, maxTurns, skippedEvents);
    }

    private static void check(boolean condition, String message) {
        if (condition) {
            passed++;
        } else {
            failed++;
            System.out.println("FAIL: " + message);
        }
    }

    private static void checkEquals(Object expected, Object actual, String message) {
        boolean equal = (expected == null) ? (actual == null) : expected.equals(actual);
        if (equal) {
            passed++;
        } else {
            failed++;
            System.out.println("FAIL: " + message + " (expected: " + expected + ", actual: " + actual + ")");
        }
    }
}
