import arena.composite.Combatant;
import arena.composite.Fighter;
import arena.composite.Hero;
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
        testArenaCanvasMatchesAndResizeBounds();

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
        checkEquals(80, fw.getMaxHp(), "Fire Warrior max HP");
        checkEquals(30, fw.getAttack(), "Fire Warrior attack");
        checkEquals(Faction.FIRE, fw.getWeapon().getFaction(), "Fire Warrior weapon faction");
        checkEquals(60, fm.getMaxHp(), "Fire Mage max HP");
        checkEquals(38, fm.getAttack(), "Fire Mage attack");
        checkEquals(Faction.FIRE, fm.getWeapon().getFaction(), "Fire Mage weapon faction");

        FactionFactory ice = new IceFactory();
        Fighter iw = ice.createWarrior();
        Fighter im = ice.createMage();

        checkEquals(Faction.ICE, ice.getFaction(), "IceFactory faction");
        checkEquals(80, iw.getMaxHp(), "Ice Warrior max HP");
        checkEquals(30, iw.getAttack(), "Ice Warrior attack");
        checkEquals(Faction.ICE, iw.getWeapon().getFaction(), "Ice Warrior weapon faction");
        checkEquals(60, im.getMaxHp(), "Ice Mage max HP");
        checkEquals(38, im.getAttack(), "Ice Mage attack");
        checkEquals(Faction.ICE, im.getWeapon().getFaction(), "Ice Mage weapon faction");
    }

    private static void testCompositeTeamDamage() {
        FactionFactory ice = new IceFactory();
        Team team = new Team("Ice Team", Faction.ICE);
        team.addMember(ice.createWarrior());
        team.addMember(ice.createMage());

        Combatant composite = team;
        checkEquals(140, composite.getHp(), "Team combined HP (80 + 60)");
        checkEquals(68, team.getTotalAttack(), "Team combined ATK (30 + 38)");
        check(composite.isAlive(), "Team should start alive");
        check(composite.canAct(), "Team should be able to act");

        int dealt = composite.takeDamage(10);
        checkEquals(20, dealt, "Team damage should hit both living fighters (10 each)");
        checkEquals(70, team.getMember(0).getHp(), "Warrior HP after team hit");
        checkEquals(50, team.getMember(1).getHp(), "Mage HP after team hit");

        // Defeat mage, then hit team again.
        team.getMember(1).takeDamage(50);
        check(!team.getMember(1).isAlive(), "Mage should be defeated");
        int dealtAfterKo = composite.takeDamage(15);
        checkEquals(15, dealtAfterKo, "Damage on team should only hit remaining living fighter");
        checkEquals(55, team.getMember(0).getHp(), "Warrior HP after second team hit");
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
        checkEquals(74, f.getHp(), "Burn turn 1 deals 6 damage (80 -> 74)");
        check(f.getState() instanceof BurningState, "Still burning after first tick");

        f.onTurnStart();
        checkEquals(68, f.getHp(), "Burn turn 2 deals 6 damage (74 -> 68)");
        check(f.getState() instanceof NormalState, "Returns to NormalState after 2 burn ticks");

        f.onTurnStart();
        checkEquals(68, f.getHp(), "No extra burn damage after returning to NormalState");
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
        Hero base = new FireFactory().createWarrior(); // 80 HP, 30 ATK
        Hero sharp = new SharpWeaponDecorator(base);
        checkEquals(38, sharp.getAttack(), "Sharp Weapon adds +8 ATK");
        check(sharp.hasSharpWeapon(), "Sharp Weapon flag is true");
        check(!sharp.hasShield(), "Shield flag is still false");

        boolean duplicateSharpBlocked = false;
        try {
            new SharpWeaponDecorator(sharp);
        } catch (IllegalStateException ex) {
            duplicateSharpBlocked = true;
        }
        check(duplicateSharpBlocked, "Second Sharp Weapon on same fighter is rejected");

        Hero both = new ShieldDecorator(sharp);
        checkEquals(38, both.getAttack(), "Attack bonus remains after adding Shield");
        check(both.hasSharpWeapon(), "Sharp Weapon flag preserved under Shield");
        check(both.hasShield(), "Shield flag is true");

        int taken = both.takeDamage(20);
        checkEquals(12, taken, "Shield reduces 20 damage to 12");
        checkEquals(68, both.getHp(), "HP reflects reduced damage");

        int tinyHit = both.takeDamage(5);
        checkEquals(0, tinyHit, "Shield clamps reduced damage to minimum 0");
        checkEquals(68, both.getHp(), "HP unchanged when damage is fully blocked");

        boolean duplicateShieldBlocked = false;
        try {
            new ShieldDecorator(both);
        } catch (IllegalStateException ex) {
            duplicateShieldBlocked = true;
        }
        check(duplicateShieldBlocked, "Second Shield on same fighter is rejected");

        // Verify reverse stacking order works identically.
        Hero reverse = new SharpWeaponDecorator(new ShieldDecorator(new IceFactory().createMage()));
        checkEquals(46, reverse.getAttack(), "Reverse stacking: Mage ATK 38 + 8 = 46");
        checkEquals(12, reverse.takeDamage(20), "Reverse stacking: 20 - 8 = 12 DMG");
    }

    private static void testDecoratorSurvivesStateChangesAndDamage() {
        Hero fighter = new ShieldDecorator(new SharpWeaponDecorator(new FireFactory().createMage()));
        checkEquals(46, fighter.getAttack(), "Initial decorated Mage ATK");

        fighter.takeDamage(20); // reduced to 12 -> 48 HP
        checkEquals(48, fighter.getHp(), "HP after damage with Shield");

        fighter.applyFreeze();
        checkEquals("Frozen", fighter.getStateName(), "State transitions to Frozen");
        checkEquals(46, fighter.getAttack(), "ATK bonus survives Freeze");
        check(fighter.hasShield() && fighter.hasSharpWeapon(), "Both bonuses survive Freeze");

        fighter.onTurnEnd(); // thaw to Normal
        checkEquals("Normal", fighter.getStateName(), "State returns to Normal");
        checkEquals(46, fighter.getAttack(), "ATK bonus survives thawing");
        checkEquals(12, fighter.takeDamage(20), "Shield still reduces damage after thawing");
    }

    private static void testShieldAbsorbsBurnThroughOuterDecorator() {
        Hero shielded = new ShieldDecorator(new IceFactory().createWarrior());
        shielded.applyBurn();
        checkEquals("Burning", shielded.getStateName(), "Shielded fighter enters Burning state");

        shielded.onTurnStart();
        checkEquals(80, shielded.getHp(), "Shield reduces 6 burn damage to 0 via outer self reference");

        shielded.onTurnStart();
        checkEquals(80, shielded.getHp(), "Second burn tick also absorbed by Shield");
        checkEquals("Normal", shielded.getStateName(), "Returns to Normal after 2 ticks");
    }

    private static void testEngineFactionChoiceAndSingleAttack() {
        BattleEngine fireEngine = new BattleEngine(Faction.FIRE);
        checkEquals(Faction.FIRE, fireEngine.getPlayerTeam().getFaction(), "Player gets Fire");
        checkEquals(Faction.ICE, fireEngine.getComputerTeam().getFaction(), "Computer gets Ice");

        // Fire Warrior single-attacks Ice Warrior (30 dmg + Burn).
        fireEngine.executeAction(GameAction.singleAttack(0, 0));
        Hero iceWarrior = fireEngine.getComputerTeam().getMember(0);
        // At start of Ice's turn, Burn immediately ticks 6 damage!
        checkEquals(44, iceWarrior.getHp(), "Ice Warrior takes 30 hit + 6 burn tick at start of turn");
        checkEquals("Burning", iceWarrior.getStateName(), "Ice Warrior is Burning");

        BattleEngine iceEngine = new BattleEngine(Faction.ICE);
        checkEquals(Faction.ICE, iceEngine.getPlayerTeam().getFaction(), "Player gets Ice");
        checkEquals(Faction.FIRE, iceEngine.getComputerTeam().getFaction(), "Computer gets Fire");

        // Ice Mage single-attacks Fire Warrior (38 dmg + Freeze).
        iceEngine.executeAction(GameAction.singleAttack(1, 0));
        Hero fireWarrior = iceEngine.getComputerTeam().getMember(0);
        checkEquals(42, fireWarrior.getHp(), "Fire Warrior takes 38 damage from Ice Mage");
        checkEquals("Frozen", fireWarrior.getStateName(), "Fire Warrior is Frozen on Fire's turn");
        check(!fireWarrior.canAct(), "Frozen Fire Warrior cannot act");
    }

    private static void testEngineTeamAttackRules() {
        BattleEngine engine = new BattleEngine(Faction.FIRE);
        // Fire Mage (38 ATK) uses team attack -> 19 dmg each, no burn, 2-turn recharge.
        engine.executeAction(GameAction.teamAttack(1)); // Turn 1 (Player)

        Hero iceWarrior = engine.getComputerTeam().getMember(0);
        Hero iceMage = engine.getComputerTeam().getMember(1);
        checkEquals(61, iceWarrior.getHp(), "Ice Warrior takes half Mage ATK (19)");
        checkEquals(41, iceMage.getHp(), "Ice Mage takes half Mage ATK (19)");
        checkEquals("Normal", iceWarrior.getStateName(), "Team attack does not burn Ice Warrior");
        checkEquals("Normal", iceMage.getStateName(), "Team attack does not burn Ice Mage");
        checkEquals(2, engine.getPlayerTeam().getMember(1).getTeamAttackCooldown(),
                "Storm cooldown is 2 right after use");
        checkEquals(0, engine.getPlayerTeam().getMember(0).getTeamAttackCooldown(),
                "Other fighter's Storm is still ready");

        // Turn 2 (Computer): uses Storm too, verify symmetric recharge rule.
        engine.executeAction(GameAction.teamAttack(0));
        checkEquals(2, engine.getComputerTeam().getMember(0).getTeamAttackCooldown(),
                "Computer Storm also starts at 2-turn cooldown");

        // Turn 3 (Player): Mage Storm shows 2 remaining, cannot use yet.
        check(!engine.isActionAllowed(1, ActionType.TEAM_ATTACK), "Mage Storm blocked at cooldown 2");
        check(engine.isActionAllowed(0, ActionType.TEAM_ATTACK), "Warrior Storm still available");
        engine.executeAction(GameAction.shield(0)); // Player turn 1 waiting
        checkEquals(1, engine.getPlayerTeam().getMember(1).getTeamAttackCooldown(),
                "Cooldown drops from 2 to 1 after 1 team turn");

        // Turn 4 (Computer)
        engine.executeAction(GameAction.shield(0));
        checkEquals(1, engine.getComputerTeam().getMember(0).getTeamAttackCooldown(),
                "Computer cooldown drops from 2 to 1 after 1 computer turn");

        // Turn 5 (Player): Mage Storm still blocked at 1.
        check(!engine.isActionAllowed(1, ActionType.TEAM_ATTACK), "Mage Storm blocked at cooldown 1");
        engine.executeAction(GameAction.sharpWeapon(0)); // Player turn 2 waiting
        checkEquals(0, engine.getPlayerTeam().getMember(1).getTeamAttackCooldown(),
                "Cooldown reaches 0 after 2 team turns");

        // Turn 6 (Computer): Computer Warrior's Storm also reaches 0 after 2 computer turns.
        engine.executeAction(GameAction.sharpWeapon(0));
        checkEquals(0, engine.getComputerTeam().getMember(0).getTeamAttackCooldown(),
                "Computer Storm recharges to 0 after 2 computer turns");

        // Turn 7 (Player): Mage Storm is ready again!
        check(engine.isActionAllowed(1, ActionType.TEAM_ATTACK), "Mage Storm is ready again on turn 7");
    }

    private static void testEngineBonusOncePerFighter() {
        BattleEngine engine = new BattleEngine(Faction.FIRE);
        engine.executeAction(GameAction.sharpWeapon(0)); // Player turn 1
        engine.executeAction(GameAction.shield(0));      // Computer turn 2
        check(!engine.isActionAllowed(0, ActionType.SHARP_WEAPON), "Cannot equip Sharp Weapon twice");
        check(engine.isActionAllowed(0, ActionType.SHIELD), "Can still stack Shield on same fighter");

        engine.executeAction(GameAction.shield(0));      // Player turn 3
        Hero playerWarrior = engine.getPlayerTeam().getMember(0);
        check(playerWarrior.hasSharpWeapon() && playerWarrior.hasShield(), "Both bonuses equipped");
        checkEquals(38, playerWarrior.getAttack(), "Decorated Warrior has 38 ATK in BattleEngine");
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
        engine.getComputerTeam().getMember(0).takeDamage(79);
        engine.getComputerTeam().getMember(1).takeDamage(59);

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
        check(avgTurns >= 10.0 && avgTurns <= 15.0,
                "Average match length should be ~10-15 turns (got " + avgTurns + ")");
        System.out.printf(
                "Simulation (100 matches): %d completed | Fire wins: %d | Ice wins: %d | Turns min/avg/max: %d/%.1f/%d | Skipped turns: %d%n",
                completed, fireWins, iceWins, minTurns, avgTurns, maxTurns, skippedEvents);
    }

    /**
     * Drives the actual ArenaCanvas UI code (handleClick, tick, paint) through complete
     * matches and verifies Victory/Defeat + Play Again + resize bounds for Restart and Cards.
     */
    private static void testArenaCanvasMatchesAndResizeBounds() {
        try {
            arena.ui.ArenaCanvas canvas = new arena.ui.ArenaCanvas();
            java.lang.reflect.Field timerF = arena.ui.ArenaCanvas.class.getDeclaredField("loopTimer");
            timerF.setAccessible(true);
            ((javax.swing.Timer) timerF.get(canvas)).stop();

            java.lang.reflect.Method startMatch = arena.ui.ArenaCanvas.class.getDeclaredMethod("startMatch", Faction.class);
            startMatch.setAccessible(true);
            java.lang.reflect.Method tick = arena.ui.ArenaCanvas.class.getDeclaredMethod("tick");
            tick.setAccessible(true);

            java.lang.reflect.Field inputF = arena.ui.ArenaCanvas.class.getDeclaredField("input");
            inputF.setAccessible(true);
            Object inputObj = inputF.get(canvas);
            java.lang.reflect.Method handleClick = inputObj.getClass().getDeclaredMethod("handleClick", int.class, int.class);
            handleClick.setAccessible(true);
            java.lang.reflect.Field playerBoxesF = inputObj.getClass().getDeclaredField("playerHitboxes");
            playerBoxesF.setAccessible(true);
            java.lang.reflect.Field enemyBoxesF = inputObj.getClass().getDeclaredField("enemyHitboxes");
            enemyBoxesF.setAccessible(true);

            java.lang.reflect.Field hudF = arena.ui.ArenaCanvas.class.getDeclaredField("hud");
            hudF.setAccessible(true);
            Object hudObj = hudF.get(canvas);
            java.lang.reflect.Field cardBoxesF = hudObj.getClass().getDeclaredField("cardHitboxes");
            cardBoxesF.setAccessible(true);
            java.lang.reflect.Field restartBtnF = hudObj.getClass().getDeclaredField("restartCornerBtn");
            restartBtnF.setAccessible(true);

            java.lang.reflect.Field overlaysF = arena.ui.ArenaCanvas.class.getDeclaredField("overlays");
            overlaysF.setAccessible(true);
            Object overlaysObj = overlaysF.get(canvas);
            java.lang.reflect.Field playAgainBtnF = overlaysObj.getClass().getDeclaredField("playAgainBtn");
            playAgainBtnF.setAccessible(true);

            java.lang.reflect.Field screenModeF = arena.ui.ArenaCanvas.class.getDeclaredField("screenMode");
            screenModeF.setAccessible(true);
            java.lang.reflect.Field inputPhaseF = arena.ui.ArenaCanvas.class.getDeclaredField("inputPhase");
            inputPhaseF.setAccessible(true);
            java.lang.reflect.Field engineF = arena.ui.ArenaCanvas.class.getDeclaredField("engine");
            engineF.setAccessible(true);
            java.lang.reflect.Field lastTickF = arena.ui.ArenaCanvas.class.getDeclaredField("lastTickNanos");
            lastTickF.setAccessible(true);

            // Check Restart and all 4 Action Cards stay inside bounds across multiple window sizes.
            int[][] sizes = {{820, 520}, {1024, 620}, {1280, 720}, {1920, 1080}};
            for (int[] sz : sizes) {
                canvas.setSize(sz[0], sz[1]);
                java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(
                        sz[0], sz[1], java.awt.image.BufferedImage.TYPE_INT_ARGB);
                java.awt.Graphics2D g = img.createGraphics();
                startMatch.invoke(canvas, Faction.ICE);
                canvas.paint(g);

                java.awt.geom.RoundRectangle2D restart = (java.awt.geom.RoundRectangle2D) restartBtnF.get(hudObj);
                check(restart.getX() >= 0 && restart.getMaxX() <= sz[0]
                                && restart.getY() >= 0 && restart.getMaxY() <= sz[1],
                        "Restart button fully visible at " + sz[0] + "x" + sz[1]);

                // Click hero 0 to display action cards and check all 4 cards stay inside bounds.
                java.awt.geom.RoundRectangle2D pBox = ((java.awt.geom.RoundRectangle2D[]) playerBoxesF.get(inputObj))[0];
                handleClick.invoke(inputObj, (int) pBox.getCenterX(), (int) pBox.getCenterY());
                canvas.paint(g);
                java.awt.geom.RoundRectangle2D[] cards = (java.awt.geom.RoundRectangle2D[]) cardBoxesF.get(hudObj);
                for (int i = 0; i < 4; i++) {
                    check(cards[i].getX() >= 0 && cards[i].getMaxX() <= sz[0]
                                    && cards[i].getY() >= 0 && cards[i].getMaxY() <= sz[1],
                            "Action card " + i + " visible at " + sz[0] + "x" + sz[1]);
                }
                g.dispose();
            }

            // Drive 10 complete UI matches through Victory/Defeat and Play Again.
            canvas.setSize(1280, 720);
            java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(
                    1280, 720, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D g = img.createGraphics();
            ComputerAI uiDriverAI = new ComputerAI(new Random(99L));
            int uiCompleted = 0;

            for (int m = 0; m < 10; m++) {
                Faction f = (m % 2 == 0) ? Faction.FIRE : Faction.ICE;
                startMatch.invoke(canvas, f);
                canvas.paint(g);

                int ticks = 0;
                while (ticks < 1200) {
                    ticks++;
                    lastTickF.setLong(canvas, System.nanoTime() - 50_000_000L);
                    tick.invoke(canvas);

                    if ("GAME_OVER".equals(screenModeF.get(canvas).toString())) {
                        canvas.paint(g);
                        uiCompleted++;
                        // Verify Play Again resets into a fresh BATTLE match.
                        java.awt.geom.RoundRectangle2D pa = (java.awt.geom.RoundRectangle2D) playAgainBtnF.get(overlaysObj);
                        handleClick.invoke(inputObj, (int) pa.getCenterX(), (int) pa.getCenterY());
                        checkEquals("BATTLE", screenModeF.get(canvas).toString(),
                                "Play Again starts a fresh match (run " + m + ")");
                        break;
                    }

                    if ("CHOOSE_HERO".equals(inputPhaseF.get(canvas).toString())) {
                        BattleEngine eng = (BattleEngine) engineF.get(canvas);
                        GameAction action = uiDriverAI.chooseAction(eng);
                        java.awt.geom.RoundRectangle2D pBox = ((java.awt.geom.RoundRectangle2D[]) playerBoxesF.get(inputObj))[action.actorIndex()];
                        handleClick.invoke(inputObj, (int) pBox.getCenterX(), (int) pBox.getCenterY());
                        canvas.paint(g);

                        int cardIndex = switch (action.type()) {
                            case SINGLE_ATTACK -> 0;
                            case TEAM_ATTACK -> 1;
                            case SHARP_WEAPON -> 2;
                            case SHIELD -> 3;
                        };
                        java.awt.geom.RoundRectangle2D cBox = ((java.awt.geom.RoundRectangle2D[]) cardBoxesF.get(hudObj))[cardIndex];
                        handleClick.invoke(inputObj, (int) cBox.getCenterX(), (int) cBox.getCenterY());
                        if (action.type() == ActionType.SINGLE_ATTACK) {
                            java.awt.geom.RoundRectangle2D eBox = ((java.awt.geom.RoundRectangle2D[]) enemyBoxesF.get(inputObj))[action.targetIndex()];
                            handleClick.invoke(inputObj, (int) eBox.getCenterX(), (int) eBox.getCenterY());
                        }
                    }
                }
            }
            g.dispose();
            checkEquals(10, uiCompleted, "All 10 UI-driven matches ended at Victory/Defeat screen");
        } catch (Exception ex) {
            check(false, "ArenaCanvas test threw exception: " + ex);
            ex.printStackTrace();
        }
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
