import arena.composite.Combatant;
import arena.composite.Fighter;
import arena.composite.Hero;
import arena.composite.Team;
import arena.decorator.SharpWeaponDecorator;
import arena.decorator.ShieldDecorator;
import arena.factory.FactionFactory;
import arena.factory.FactionRegistry;
import arena.factory.FireFactory;
import arena.factory.IceFactory;
import arena.game.ActionResult;
import arena.game.BattleEngine;
import arena.game.ComputerAI;
import arena.model.ActionType;
import arena.model.Faction;
import arena.model.FactionTheme;
import arena.model.FighterRole;
import arena.model.GameAction;
import arena.state.BurningState;
import arena.state.FrozenState;
import arena.state.NormalState;
import arena.strategy.AIStrategy;
import arena.strategy.RandomStrategy;
import arena.strategy.TacticalStrategy;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Random;

/**
 * Plain Java test suite for Elemental Arena (no external libraries).
 * Covers all five design patterns, every game rule, balance over 10,000 matches
 * per starting order, and real UI rendering/interaction checks.
 */
public class ArenaTest {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("Running Elemental Arena tests...");

        testAbstractFactoryAndRegistry();
        testCompositeTeamDamage();
        testCompositeNarrowedContract();
        testStateNormalAndBurn();
        testStateFreezeAndThawImmunity();
        testSingleStateAtATime();
        testDecoratorStackingAndLimits();
        testDecoratorSurvivesStateChangesAndDamage();
        testShieldReducesBurnThroughOuterDecorator();
        testEngineFactionChoiceAndSingleAttack();
        testActionResultSeparatesAttackAndBurnDamage();
        testEngineTeamAttackRules();
        testEngineBonusOncePerFighter();
        testEngineLegalActionsSingleSourceOfTruth();
        testEngineSkipsTurnWhenNoFighterCanAct();
        testEngineVictoryAndGameOverGuard();
        testRandomStartingTeamSelection();
        testStrategyPatternAndTacticalAI();
        testSimulate100FullMatches();
        testBalance20000Matches();
        testArenaCanvasMatchesAndResizeBounds();
        testTurnPacingIntroAndSkipRules();

        System.out.println();
        System.out.println("Test summary: " + passed + " passed, " + failed + " failed.");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testAbstractFactoryAndRegistry() {
        FactionFactory fire = FactionRegistry.getFactory(Faction.FIRE);
        Fighter fw = fire.createWarrior();
        Fighter fm = fire.createMage();

        checkEquals(Faction.FIRE, fire.getFaction(), "FireFactory faction");
        checkEquals(80, fw.getMaxHp(), "Fire Warrior max HP");
        checkEquals(30, fw.getAttack(), "Fire Warrior attack");
        checkEquals(Faction.FIRE, fw.getWeapon().getFaction(), "Fire Warrior weapon faction");
        checkEquals(60, fm.getMaxHp(), "Fire Mage max HP");
        checkEquals(38, fm.getAttack(), "Fire Mage attack");
        checkEquals(Faction.FIRE, fm.getWeapon().getFaction(), "Fire Mage weapon faction");
        check(fire.getTheme() != null && !fire.getTheme().key().isEmpty(), "Fire theme present");
        checkEquals("fire", fire.getTheme().key(), "Fire theme key");
        check(fire.createElementalEffect() != null, "Fire elemental effect present");

        FactionFactory ice = FactionRegistry.getFactory(Faction.ICE);
        Fighter iw = ice.createWarrior();
        Fighter im = ice.createMage();

        checkEquals(Faction.ICE, ice.getFaction(), "IceFactory faction");
        checkEquals(80, iw.getMaxHp(), "Ice Warrior max HP");
        checkEquals(30, iw.getAttack(), "Ice Warrior attack");
        checkEquals(Faction.ICE, iw.getWeapon().getFaction(), "Ice Warrior weapon faction");
        checkEquals(60, im.getMaxHp(), "Ice Mage max HP");
        checkEquals(38, im.getAttack(), "Ice Mage attack");
        checkEquals(Faction.ICE, im.getWeapon().getFaction(), "Ice Mage weapon faction");
        FactionTheme iceTheme = FactionRegistry.getTheme(Faction.ICE);
        checkEquals("ice", iceTheme.key(), "Ice theme key");
        check(!iceTheme.risingParticles(), "Ice particles fall downward");
        check(fire.getTheme().risingParticles(), "Fire particles rise upward");

        boolean nullRejected = false;
        try {
            FactionRegistry.getFactory(null);
        } catch (IllegalArgumentException ex) {
            nullRejected = true;
        }
        check(nullRejected, "FactionRegistry rejects null faction instead of falling back");

        checkEquals(FireFactory.class, BattleEngine.createFactory(Faction.FIRE).getClass(),
                "BattleEngine resolves FireFactory via registry");
        checkEquals(IceFactory.class, BattleEngine.createFactory(Faction.ICE).getClass(),
                "BattleEngine resolves IceFactory via registry");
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

        team.getMember(1).takeDamage(50);
        check(!team.getMember(1).isAlive(), "Mage should be defeated");
        int dealtAfterKo = composite.takeDamage(15);
        checkEquals(15, dealtAfterKo, "Damage on team should only hit remaining living fighter");
        checkEquals(55, team.getMember(0).getHp(), "Warrior HP after second team hit");
        checkEquals(0, team.getMember(1).getHp(), "Defeated mage HP stays 0");
        check(composite.isAlive(), "Team stays alive with one living fighter");
    }

    private static void testCompositeNarrowedContract() {
        List<String> combatantMethods = java.util.Arrays.stream(Combatant.class.getDeclaredMethods())
                .map(Method::getName)
                .toList();
        check(!combatantMethods.contains("getRole"), "Combatant does not expose getRole");
        check(!combatantMethods.contains("getWeapon"), "Combatant does not expose getWeapon");
        check(!combatantMethods.contains("getState"), "Combatant does not expose getState");
        check(!combatantMethods.contains("setState"), "Combatant does not expose setState");
        check(!combatantMethods.contains("hasShield"), "Combatant does not expose hasShield");
        check(!combatantMethods.contains("applyBurn"), "Combatant does not expose applyBurn");
        check(!combatantMethods.contains("applyFreeze"), "Combatant does not expose applyFreeze");
        check(combatantMethods.contains("takeDamage"), "Combatant exposes takeDamage");
        check(combatantMethods.contains("onTurnStart"), "Combatant exposes onTurnStart");
        check(combatantMethods.contains("onTurnEnd"), "Combatant exposes onTurnEnd");
        check(Hero.class.isAssignableFrom(Fighter.class), "Fighter implements Hero");
        check(Hero.class.isAssignableFrom(SharpWeaponDecorator.class), "Decorators implement Hero");
        check(Combatant.class.isAssignableFrom(Team.class), "Team implements Combatant");
        check(!Hero.class.isAssignableFrom(Team.class), "Team does not implement Hero");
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
        checkEquals(80 - BurningState.BURN_DAMAGE, f.getHp(), "Burn turn 1 deals BURN_DAMAGE");
        check(f.getState() instanceof BurningState, "Still burning after first tick");

        f.onTurnStart();
        checkEquals(80 - 2 * BurningState.BURN_DAMAGE, f.getHp(), "Burn turn 2 deals BURN_DAMAGE");
        check(f.getState() instanceof NormalState, "Returns to NormalState after 2 burn ticks");

        f.onTurnStart();
        checkEquals(80 - 2 * BurningState.BURN_DAMAGE, f.getHp(), "No extra burn damage after returning to NormalState");
    }

    private static void testStateFreezeAndThawImmunity() {
        Fighter f = new FireFactory().createWarrior();

        f.applyFreeze();
        check(f.getState() instanceof FrozenState, "applyFreeze sets FrozenState");
        check(!f.canAct(), "Frozen fighter cannot act");

        f.onTurnStart();
        check(!f.canAct(), "Still cannot act during the frozen turn");
        f.onTurnEnd();
        check(f.getState() instanceof NormalState, "Thaws to NormalState at turn end");
        check(f.canAct(), "Can act after thawing");
        check(f.isFreezeImmune(), "Has freeze immunity right after thawing");

        f.applyFreeze();
        check(f.getState() instanceof NormalState, "Cannot be frozen again right after thawing");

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

        fighter.onTurnEnd();
        checkEquals("Normal", fighter.getStateName(), "State returns to Normal");
        checkEquals(46, fighter.getAttack(), "ATK bonus survives thawing");
        checkEquals(12, fighter.takeDamage(20), "Shield still reduces damage after thawing");
    }

    private static void testShieldReducesBurnThroughOuterDecorator() {
        Hero shielded = new ShieldDecorator(new IceFactory().createWarrior());
        int expectedPerTick = Math.max(0, BurningState.BURN_DAMAGE - ShieldDecorator.DAMAGE_REDUCTION);
        shielded.applyBurn();
        checkEquals("Burning", shielded.getStateName(), "Shielded fighter enters Burning state");

        shielded.onTurnStart();
        checkEquals(80 - expectedPerTick, shielded.getHp(),
                "Shield reduces burn damage via outer self reference (" + BurningState.BURN_DAMAGE + " - 8 = " + expectedPerTick + ")");

        shielded.onTurnStart();
        checkEquals(80 - 2 * expectedPerTick, shielded.getHp(),
                "Second burn tick also passes through outer Shield decorator");
        checkEquals("Normal", shielded.getStateName(), "Returns to Normal after 2 ticks");

        // Also verify when Shield is wrapped INSIDE SharpWeaponDecorator.
        Hero nested = new SharpWeaponDecorator(new ShieldDecorator(new IceFactory().createWarrior()));
        nested.applyBurn();
        nested.onTurnStart();
        checkEquals(80 - expectedPerTick, nested.getHp(),
                "Burn passes through full decorator chain even with SharpWeapon outside Shield");
    }

    private static void testEngineFactionChoiceAndSingleAttack() {
        BattleEngine fireEngine = new BattleEngine(Faction.FIRE, true);
        checkEquals(Faction.FIRE, fireEngine.getPlayerTeam().getFaction(), "Player gets Fire");
        checkEquals(Faction.ICE, fireEngine.getComputerTeam().getFaction(), "Computer gets Ice");

        fireEngine.executeAction(GameAction.singleAttack(0, 0));
        Hero iceWarrior = fireEngine.getComputerTeam().getMember(0);
        checkEquals(80 - 30 - BurningState.BURN_DAMAGE, iceWarrior.getHp(),
                "Ice Warrior takes 30 hit + burn tick at start of turn");
        checkEquals("Burning", iceWarrior.getStateName(), "Ice Warrior is Burning");

        BattleEngine iceEngine = new BattleEngine(Faction.ICE, true);
        checkEquals(Faction.ICE, iceEngine.getPlayerTeam().getFaction(), "Player gets Ice");
        checkEquals(Faction.FIRE, iceEngine.getComputerTeam().getFaction(), "Computer gets Fire");

        iceEngine.executeAction(GameAction.singleAttack(1, 0));
        Hero fireWarrior = iceEngine.getComputerTeam().getMember(0);
        checkEquals(42, fireWarrior.getHp(), "Fire Warrior takes 38 damage from Ice Mage");
        checkEquals("Frozen", fireWarrior.getStateName(), "Fire Warrior is Frozen on Fire's turn");
        check(!fireWarrior.canAct(), "Frozen Fire Warrior cannot act");
    }

    private static void testActionResultSeparatesAttackAndBurnDamage() {
        // 1. Single Fire attack (30) + immediate next-turn burn tick (14) must be reported separately.
        BattleEngine engine = new BattleEngine(Faction.FIRE, true);
        ActionResult strike = engine.executeAction(GameAction.singleAttack(0, 0));
        checkEquals(30, strike.directDamageFor(0), "ActionResult reports direct strike damage (30), not 44");
        checkEquals(30, strike.totalDirectDamage(), "ActionResult totalDirectDamage is 30");
        check(strike.wasTargetHit(0), "Target 0 marked as hit");
        check(!strike.wasDefeatedByAttack(0), "Target 0 not defeated by strike");
        check(strike.statusChanged(), "Strike changed target state");
        checkEquals("Burning", strike.targetStateAfterHit(), "Target state after hit is Burning");
        check(!strike.turnSkipped(), "Enemy turn was not skipped");
        checkEquals(1, strike.turnStartDamages().size(), "One turn-start burn tick reported");
        ActionResult.TurnStartDamage burnTick = strike.turnStartDamages().get(0);
        checkEquals(BurningState.BURN_DAMAGE, burnTick.damage(), "Burn tick damage reported separately (14)");
        checkEquals("Ice Warrior", burnTick.heroName(), "Burn tick identifies hero");
        check(!burnTick.isPlayerSide(), "Burn tick occurred on computer side");
        checkEquals("Burning", burnTick.stateName(), "Burn tick records Burning state");
        checkEquals(80 - 30 - BurningState.BURN_DAMAGE, engine.getComputerTeam().getMember(0).getHp(),
                "Engine HP still reflects both 30 hit and 14 burn");

        // 2. Storm against a burning enemy separates Storm damage from the enemy's burn tick.
        BattleEngine stormEngine = new BattleEngine(Faction.FIRE, true);
        stormEngine.getComputerTeam().getMember(0).applyBurn();
        ActionResult storm = stormEngine.executeAction(GameAction.teamAttack(1)); // Fire Mage Storm: 19 each
        checkEquals(19, storm.directDamageFor(0), "Storm direct damage on Ice Warrior is 19");
        checkEquals(19, storm.directDamageFor(1), "Storm direct damage on Ice Mage is 19");
        checkEquals(38, storm.totalDirectDamage(), "Storm total direct damage is 38");
        checkEquals(1, storm.turnStartDamages().size(), "Burn tick after Storm reported separately");
        checkEquals(BurningState.BURN_DAMAGE, storm.turnStartDamages().get(0).damage(),
                "Burn tick after Storm is 14");

        // 3. Target surviving attack at low HP and dying to burn is NOT flagged defeatedByAttack.
        BattleEngine burnKoEngine = new BattleEngine(Faction.FIRE, true);
        burnKoEngine.getComputerTeam().getMember(0).takeDamage(40); // 40 HP left
        ActionResult burnKo = burnKoEngine.executeAction(GameAction.singleAttack(0, 0)); // 30 hit -> 10 HP, then 14 burn -> 0 HP
        checkEquals(30, burnKo.directDamageFor(0), "Direct damage before burn KO is 30");
        check(!burnKo.wasDefeatedByAttack(0), "Target survived the strike itself before burn tick");
        check(!burnKoEngine.getComputerTeam().getMember(0).isAlive(), "Target defeated after burn tick");
        checkEquals(10, burnKo.turnStartDamages().get(0).damage(), "Burn tick clamped to remaining 10 HP");

        // 4. Frozen skip sets turnSkipped flag on ActionResult.
        BattleEngine skipEngine = new BattleEngine(Faction.ICE, true);
        skipEngine.getComputerTeam().getMember(0).takeDamage(FighterRole.WARRIOR.getMaxHp());
        ActionResult skip = skipEngine.executeAction(GameAction.singleAttack(0, 1));
        check(skip.turnSkipped(), "ActionResult reports turnSkipped when all enemies are frozen");
    }

    private static void testEngineTeamAttackRules() {
        BattleEngine engine = new BattleEngine(Faction.FIRE, true);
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

        engine.executeAction(GameAction.teamAttack(0)); // Turn 2 (Computer)
        checkEquals(2, engine.getComputerTeam().getMember(0).getTeamAttackCooldown(),
                "Computer Storm also starts at 2-turn cooldown");

        check(!engine.isActionAllowed(1, ActionType.TEAM_ATTACK), "Mage Storm blocked at cooldown 2");
        check(engine.isActionAllowed(0, ActionType.TEAM_ATTACK), "Warrior Storm still available");
        engine.executeAction(GameAction.shield(0)); // Turn 3 (Player)
        checkEquals(1, engine.getPlayerTeam().getMember(1).getTeamAttackCooldown(),
                "Cooldown drops from 2 to 1 after 1 team turn");

        engine.executeAction(GameAction.shield(0)); // Turn 4 (Computer)
        checkEquals(1, engine.getComputerTeam().getMember(0).getTeamAttackCooldown(),
                "Computer cooldown drops from 2 to 1 after 1 computer turn");

        check(!engine.isActionAllowed(1, ActionType.TEAM_ATTACK), "Mage Storm blocked at cooldown 1");
        engine.executeAction(GameAction.sharpWeapon(0)); // Turn 5 (Player)
        checkEquals(0, engine.getPlayerTeam().getMember(1).getTeamAttackCooldown(),
                "Cooldown reaches 0 after 2 team turns");

        engine.executeAction(GameAction.sharpWeapon(0)); // Turn 6 (Computer)
        checkEquals(0, engine.getComputerTeam().getMember(0).getTeamAttackCooldown(),
                "Computer Storm recharges to 0 after 2 computer turns");

        check(engine.isActionAllowed(1, ActionType.TEAM_ATTACK), "Mage Storm is ready again on turn 7");
    }

    private static void testEngineBonusOncePerFighter() {
        BattleEngine engine = new BattleEngine(Faction.FIRE, true);
        engine.executeAction(GameAction.sharpWeapon(0));
        engine.executeAction(GameAction.shield(0));
        check(!engine.isActionAllowed(0, ActionType.SHARP_WEAPON), "Cannot equip Sharp Weapon twice");
        check(engine.isActionAllowed(0, ActionType.SHIELD), "Can still stack Shield on same fighter");

        engine.executeAction(GameAction.shield(0));
        Hero playerWarrior = engine.getPlayerTeam().getMember(0);
        check(playerWarrior.hasSharpWeapon() && playerWarrior.hasShield(), "Both bonuses equipped");
        checkEquals(38, playerWarrior.getAttack(), "Decorated Warrior has 38 ATK in BattleEngine");
        check(!engine.isActionAllowed(0, ActionType.SHIELD), "Cannot equip Shield twice");
    }

    private static void testEngineLegalActionsSingleSourceOfTruth() {
        BattleEngine engine = new BattleEngine(Faction.ICE, true);
        engine.executeAction(GameAction.teamAttack(0));
        engine.executeAction(GameAction.shield(0));

        List<GameAction> legal = engine.getLegalActions();
        for (GameAction action : legal) {
            check(engine.isActionAllowed(action.actorIndex(), action.type()),
                    "Every action from getLegalActions is allowed: " + action);
        }
        check(!engine.isActionAllowed(99, ActionType.SINGLE_ATTACK), "Out-of-range actor rejected");
        check(!engine.isActionAllowed(0, null), "Null action type rejected");
        check(legal.stream().noneMatch(a -> a.actorIndex() == 0 && a.type() == ActionType.TEAM_ATTACK),
                "Cooldown Storm absent from getLegalActions");
    }

    private static void testEngineSkipsTurnWhenNoFighterCanAct() {
        BattleEngine engine = new BattleEngine(Faction.ICE, true);
        engine.getComputerTeam().getMember(0).takeDamage(FighterRole.WARRIOR.getMaxHp());
        check(!engine.getComputerTeam().getMember(0).isAlive(), "Fire Warrior defeated for setup");

        engine.executeAction(GameAction.singleAttack(0, 1));

        check(engine.isPlayerTurn(), "Turn returns to Ice after Fire's turn is skipped");
        checkEquals(3, engine.getTurnNumber(), "Turn counter advanced past skipped turn 2 to turn 3");
        checkEquals("Normal", engine.getComputerTeam().getMember(1).getStateName(), "Fire Mage thawed");
        check(engine.getComputerTeam().getMember(1).isFreezeImmune(), "Fire Mage has thaw immunity");

        boolean loggedSkip = engine.getBattleLog().stream().anyMatch(line -> line.contains("turn skipped"));
        check(loggedSkip, "Battle log records the skipped turn");
    }

    private static void testEngineVictoryAndGameOverGuard() {
        BattleEngine engine = new BattleEngine(Faction.FIRE, true);
        engine.getComputerTeam().getMember(0).takeDamage(79);
        engine.getComputerTeam().getMember(1).takeDamage(59);

        engine.executeAction(GameAction.teamAttack(0));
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

    private static void testRandomStartingTeamSelection() {
        Random rng = new Random(2026L);
        int playerFirst = 0;
        int computerFirst = 0;
        for (int i = 0; i < 1000; i++) {
            BattleEngine engine = new BattleEngine(Faction.FIRE, rng);
            if (engine.isPlayerTurn()) {
                playerFirst++;
            } else {
                computerFirst++;
            }
        }
        check(playerFirst > 400 && playerFirst < 600,
                "Random starting team gives balanced player-first count (got " + playerFirst + "/1000)");
        check(computerFirst > 400 && computerFirst < 600,
                "Random starting team gives balanced computer-first count (got " + computerFirst + "/1000)");

        // Same seed produces identical starting sequence.
        BattleEngine a = new BattleEngine(Faction.ICE, new Random(77L));
        BattleEngine b = new BattleEngine(Faction.ICE, new Random(77L));
        checkEquals(a.isPlayerTurn(), b.isPlayerTurn(), "Injectable Random makes start order deterministic");
    }

    private static void testStrategyPatternAndTacticalAI() {
        AIStrategy easy = new RandomStrategy(new Random(42L));
        AIStrategy hard = new TacticalStrategy(new Random(42L));
        checkEquals("Easy", easy.getName(), "RandomStrategy name is Easy");
        checkEquals("Hard", hard.getName(), "TacticalStrategy name is Hard");

        ComputerAI ai = new ComputerAI(easy);
        checkEquals("Easy", ai.getStrategy().getName(), "ComputerAI starts with Easy");
        ai.setStrategy(hard);
        checkEquals("Hard", ai.getStrategy().getName(), "ComputerAI swaps to Hard at runtime");

        // 1. TacticalStrategy takes highest-attack knockout when both enemies are killable by single attack (not Storm).
        BattleEngine koEngine = new BattleEngine(Faction.FIRE, true);
        koEngine.getComputerTeam().getMember(0).takeDamage(55); // Warrior at 25 HP (30 ATK)
        koEngine.getComputerTeam().getMember(1).takeDamage(35); // Mage at 25 HP (38 ATK)
        GameAction koAction = hard.chooseAction(koEngine);
        checkEquals(ActionType.SINGLE_ATTACK, koAction.type(), "Tactical AI chooses KO single attack");
        checkEquals(1, koAction.targetIndex(), "Tactical AI prioritizes higher-attack Mage KO");

        // 2. TacticalStrategy avoids useless Freeze on an already-frozen target.
        BattleEngine freezeEngine = new BattleEngine(Faction.ICE, true);
        freezeEngine.getComputerTeam().getMember(0).applyFreeze(); // Fire Warrior already Frozen
        // Make Warrior's Storm on cooldown so single attacks vs buffs compete cleanly.
        freezeEngine.getPlayerTeam().getMember(0).markTeamAttackUsed();
        freezeEngine.getPlayerTeam().getMember(1).markTeamAttackUsed();
        GameAction freezeChoice = hard.chooseAction(freezeEngine);
        check(!(freezeChoice.type() == ActionType.SINGLE_ATTACK && freezeChoice.targetIndex() == 0),
                "Tactical AI avoids wasting Freeze on already-frozen Fire Warrior");

        // 3. TacticalStrategy avoids wasting Freeze on a freeze-immune target.
        BattleEngine immuneEngine = new BattleEngine(Faction.ICE, true);
        immuneEngine.getComputerTeam().getMember(0).setFreezeImmune(true);
        immuneEngine.getPlayerTeam().getMember(0).markTeamAttackUsed();
        immuneEngine.getPlayerTeam().getMember(1).markTeamAttackUsed();
        GameAction immuneChoice = hard.chooseAction(immuneEngine);
        check(!(immuneChoice.type() == ActionType.SINGLE_ATTACK && immuneChoice.targetIndex() == 0),
                "Tactical AI avoids wasting Freeze on freeze-immune Fire Warrior");

        // 4. TacticalStrategy uses Storm when it hits two targets and scores a lethal hit.
        BattleEngine stormEngine = new BattleEngine(Faction.FIRE, true);
        stormEngine.getComputerTeam().getMember(0).takeDamage(65); // 15 HP (survives 15 Storm dmg? no, dies to Mage 19!)
        stormEngine.getComputerTeam().getMember(1).takeDamage(45); // 15 HP (dies to Mage 19!)
        GameAction stormChoice = hard.chooseAction(stormEngine);
        checkEquals(ActionType.TEAM_ATTACK, stormChoice.type(),
                "Tactical AI uses Storm to knock out both low-HP enemies");

        // 5. Injectable Random produces repeatable choices for RandomStrategy.
        BattleEngine repA = new BattleEngine(Faction.FIRE, true);
        BattleEngine repB = new BattleEngine(Faction.FIRE, true);
        checkEquals(new RandomStrategy(new Random(999L)).chooseAction(repA),
                new RandomStrategy(new Random(999L)).chooseAction(repB),
                "RandomStrategy with same seed chooses identical action");
    }

    private static void testSimulate100FullMatches() {
        final int totalMatches = 100;
        final int maxTurnsPerMatch = 200;
        ComputerAI ai = new ComputerAI(new RandomStrategy(new Random(42L)));

        int fireWins = 0;
        int iceWins = 0;
        int completed = 0;
        int minTurns = Integer.MAX_VALUE;
        int maxTurns = 0;
        int totalTurns = 0;
        int skippedEvents = 0;

        for (int match = 0; match < totalMatches; match++) {
            Faction firstFaction = (match % 2 == 0) ? Faction.FIRE : Faction.ICE;
            BattleEngine engine = new BattleEngine(firstFaction, true);

            int safety = 0;
            while (!engine.isGameOver() && safety < maxTurnsPerMatch) {
                engine.executeAction(ai.chooseAction(engine));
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
                "Average match length should be 10-15 turns (got " + avgTurns + ")");
        System.out.printf(
                "Simulation (100 matches): %d completed | Fire wins: %d | Ice wins: %d | Turns min/avg/max: %d/%.1f/%d | Skipped turns: %d%n",
                completed, fireWins, iceWins, minTurns, avgTurns, maxTurns, skippedEvents);
    }

    private static void testBalance20000Matches() {
        final int perOrder = 10_000;
        long[] fireFirst = runBalanceOrder(Faction.FIRE, perOrder, 12345L);
        long[] iceFirst = runBalanceOrder(Faction.ICE, perOrder, 67890L);

        double fFirstFirePct = fireFirst[0] * 100.0 / perOrder;
        double fFirstAvgTurns = (double) fireFirst[1] / perOrder;
        double iFirstFirePct = iceFirst[0] * 100.0 / perOrder;
        double iFirstAvgTurns = (double) iceFirst[1] / perOrder;
        double combinedFirePct = (fireFirst[0] + iceFirst[0]) * 100.0 / (perOrder * 2);
        double combinedAvgTurns = (double) (fireFirst[1] + iceFirst[1]) / (perOrder * 2);

        System.out.printf(
                "Balance (10k/order, BURN=%d): First=Fire -> Fire %.2f%% (avg %.2f turns, skipped %d) | First=Ice -> Fire %.2f%% (avg %.2f turns, skipped %d) | Combined -> Fire %.2f%% / Ice %.2f%% (avg %.2f turns)%n",
                BurningState.BURN_DAMAGE,
                fFirstFirePct, fFirstAvgTurns, fireFirst[2],
                iFirstFirePct, iFirstAvgTurns, iceFirst[2],
                combinedFirePct, 100.0 - combinedFirePct, combinedAvgTurns);

        check(fFirstAvgTurns >= 10.0 && fFirstAvgTurns <= 15.0,
                "First=Fire avg turns in 10-15 range (got " + fFirstAvgTurns + ")");
        check(iFirstAvgTurns >= 10.0 && iFirstAvgTurns <= 15.0,
                "First=Ice avg turns in 10-15 range (got " + iFirstAvgTurns + ")");
        check(combinedFirePct >= 45.0 && combinedFirePct <= 55.0,
                "Combined random-start win rate in 45-55% range (got " + combinedFirePct + "%)");
    }

    private static long[] runBalanceOrder(Faction firstFaction, int matches, long seed) {
        ComputerAI ai = new ComputerAI(new RandomStrategy(new Random(seed)));
        long fireWins = 0;
        long totalTurns = 0;
        long skipped = 0;
        for (int i = 0; i < matches; i++) {
            BattleEngine engine = new BattleEngine(firstFaction, true);
            int safety = 0;
            while (!engine.isGameOver() && safety < 200) {
                engine.executeAction(ai.chooseAction(engine));
                safety++;
            }
            if (engine.getWinner().getFaction() == Faction.FIRE) {
                fireWins++;
            }
            totalTurns += engine.getTurnNumber();
            for (String line : engine.getBattleLog()) {
                if (line.contains("turn skipped")) {
                    skipped++;
                }
            }
        }
        return new long[]{fireWins, totalTurns, skipped};
    }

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
            java.lang.reflect.Method getDifficulty = arena.ui.ArenaCanvas.class.getDeclaredMethod("getDifficultyName");
            getDifficulty.setAccessible(true);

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
            java.lang.reflect.Field easyBtnF = overlaysObj.getClass().getDeclaredField("easyBtn");
            easyBtnF.setAccessible(true);
            java.lang.reflect.Field hardBtnF = overlaysObj.getClass().getDeclaredField("hardBtn");
            hardBtnF.setAccessible(true);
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

            // Check Start screen difficulty toggle (Easy / Hard) works cleanly.
            canvas.setSize(1280, 720);
            java.awt.image.BufferedImage startImg = new java.awt.image.BufferedImage(
                    1280, 720, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D sg = startImg.createGraphics();
            canvas.paint(sg);
            sg.dispose();
            java.awt.geom.RoundRectangle2D hardBtn = (java.awt.geom.RoundRectangle2D) hardBtnF.get(overlaysObj);
            java.awt.geom.RoundRectangle2D easyBtn = (java.awt.geom.RoundRectangle2D) easyBtnF.get(overlaysObj);
            check(hardBtn.getX() >= 0 && hardBtn.getMaxX() <= 1280 && hardBtn.getY() >= 0 && hardBtn.getMaxY() <= 720,
                    "Hard difficulty button visible at 1280x720");
            handleClick.invoke(inputObj, (int) hardBtn.getCenterX(), (int) hardBtn.getCenterY());
            checkEquals("Hard", getDifficulty.invoke(canvas), "Clicking Hard switches AI strategy to Hard");
            handleClick.invoke(inputObj, (int) easyBtn.getCenterX(), (int) easyBtn.getCenterY());
            checkEquals("Easy", getDifficulty.invoke(canvas), "Clicking Easy switches AI strategy to Easy");

            // Check Restart and all 4 Action Cards stay inside bounds across multiple window sizes.
            int[][] sizes = {{820, 520}, {1024, 620}, {1280, 720}, {1920, 1080}};
            for (int[] sz : sizes) {
                canvas.setSize(sz[0], sz[1]);
                java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(
                        sz[0], sz[1], java.awt.image.BufferedImage.TYPE_INT_ARGB);
                java.awt.Graphics2D g = img.createGraphics();
                startMatch.invoke(canvas, Faction.ICE);
                // Force player turn for action card bounds check.
                BattleEngine eng = (BattleEngine) engineF.get(canvas);
                eng.startNewMatch(Faction.ICE, true);
                inputPhaseF.set(canvas, java.util.Arrays.stream(inputPhaseF.getType().getEnumConstants())
                        .filter(e -> "CHOOSE_HERO".equals(e.toString()))
                        .findFirst().orElseThrow());
                canvas.paint(g);

                java.awt.geom.RoundRectangle2D restart = (java.awt.geom.RoundRectangle2D) restartBtnF.get(hudObj);
                check(restart.getX() >= 0 && restart.getMaxX() <= sz[0]
                                && restart.getY() >= 0 && restart.getMaxY() <= sz[1],
                        "Restart button fully visible at " + sz[0] + "x" + sz[1]);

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
            ComputerAI uiDriverAI = new ComputerAI(new RandomStrategy(new Random(99L)));
            int uiCompleted = 0;

            for (int m = 0; m < 10; m++) {
                Faction f = (m % 2 == 0) ? Faction.FIRE : Faction.ICE;
                startMatch.invoke(canvas, f);
                canvas.paint(g);

                int ticks = 0;
                while (ticks < 2800) {
                    ticks++;
                    lastTickF.setLong(canvas, System.nanoTime() - 50_000_000L);
                    tick.invoke(canvas);

                    if ("GAME_OVER".equals(screenModeF.get(canvas).toString())) {
                        canvas.paint(g);
                        uiCompleted++;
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

    private static void testTurnPacingIntroAndSkipRules() {
        try {
            arena.ui.ArenaCanvas canvas = new arena.ui.ArenaCanvas();
            canvas.setSize(1280, 720);
            java.lang.reflect.Field timerF = arena.ui.ArenaCanvas.class.getDeclaredField("loopTimer");
            timerF.setAccessible(true);
            ((javax.swing.Timer) timerF.get(canvas)).stop();

            java.lang.reflect.Method startMatch = arena.ui.ArenaCanvas.class.getDeclaredMethod("startMatch", Faction.class);
            startMatch.setAccessible(true);
            java.lang.reflect.Method tick = arena.ui.ArenaCanvas.class.getDeclaredMethod("tick");
            tick.setAccessible(true);
            java.lang.reflect.Method getLastSentence = arena.ui.ArenaCanvas.class.getDeclaredMethod("getLastOutcomeSentence");
            getLastSentence.setAccessible(true);
            java.lang.reflect.Method execAnim = arena.ui.ArenaCanvas.class.getDeclaredMethod("executeAnimatedAction", GameAction.class, boolean.class);
            execAnim.setAccessible(true);

            java.lang.reflect.Field inputF = arena.ui.ArenaCanvas.class.getDeclaredField("input");
            inputF.setAccessible(true);
            Object inputObj = inputF.get(canvas);
            java.lang.reflect.Method handleKey = inputObj.getClass().getDeclaredMethod("handleKeyPressed", int.class);
            handleKey.setAccessible(true);
            java.lang.reflect.Method handleClick = inputObj.getClass().getDeclaredMethod("handleClick", int.class, int.class);
            handleClick.setAccessible(true);

            java.lang.reflect.Field inputPhaseF = arena.ui.ArenaCanvas.class.getDeclaredField("inputPhase");
            inputPhaseF.setAccessible(true);
            java.lang.reflect.Field engineF = arena.ui.ArenaCanvas.class.getDeclaredField("engine");
            engineF.setAccessible(true);
            java.lang.reflect.Field lastTickF = arena.ui.ArenaCanvas.class.getDeclaredField("lastTickNanos");
            lastTickF.setAccessible(true);
            java.lang.reflect.Field animF = arena.ui.ArenaCanvas.class.getDeclaredField("animator");
            animF.setAccessible(true);
            Object animObj = animF.get(canvas);
            java.lang.reflect.Method getAnim = animObj.getClass().getDeclaredMethod("getActiveAnimation");
            getAnim.setAccessible(true);

            // 1. startMatch enters INTRO and lasts ~2.5 s.
            startMatch.invoke(canvas, Faction.FIRE);
            checkEquals("INTRO", inputPhaseF.get(canvas).toString(), "startMatch enters INTRO stage");
            for (int i = 0; i < 40; i++) { // 40 * 0.05s = 2.0s < 2.5s
                lastTickF.setLong(canvas, System.nanoTime() - 50_000_000L);
                tick.invoke(canvas);
            }
            checkEquals("INTRO", inputPhaseF.get(canvas).toString(), "INTRO still active at 2.0s");
            for (int i = 0; i < 12; i++) { // total 2.6s > 2.5s
                lastTickF.setLong(canvas, System.nanoTime() - 50_000_000L);
                tick.invoke(canvas);
            }
            String afterIntro = inputPhaseF.get(canvas).toString();
            check("CHOOSE_HERO".equals(afterIntro) || "ENEMY_BANNER".equals(afterIntro),
                    "INTRO transitions to CHOOSE_HERO or ENEMY_BANNER (got " + afterIntro + ")");

            // 2. Space skips INTRO cleanly, and does NOT skip CHOOSE_HERO.
            startMatch.invoke(canvas, Faction.FIRE);
            BattleEngine eng = (BattleEngine) engineF.get(canvas);
            eng.startNewMatch(Faction.FIRE, true);
            handleKey.invoke(inputObj, java.awt.event.KeyEvent.VK_SPACE);
            checkEquals("CHOOSE_HERO", inputPhaseF.get(canvas).toString(), "Space skips INTRO to CHOOSE_HERO");
            handleKey.invoke(inputObj, java.awt.event.KeyEvent.VK_SPACE);
            checkEquals("CHOOSE_HERO", inputPhaseF.get(canvas).toString(), "Space never skips player CHOOSE_HERO");

            // 3. Restored animation durations (0.78s Strike, 0.95s Storm) + 1.55s POST_ACTION_HOLD.
            execAnim.invoke(canvas, GameAction.teamAttack(1), true);
            Object stormAnim = getAnim.invoke(animObj);
            java.lang.reflect.Field durF = stormAnim.getClass().getDeclaredField("duration");
            durF.setAccessible(true);
            check(Math.abs(durF.getDouble(stormAnim) - 0.95) < 0.001, "Storm animation restored to 0.95s");
            for (int i = 0; i < 21; i++) { // 1.05s > 0.95s
                lastTickF.setLong(canvas, System.nanoTime() - 50_000_000L);
                tick.invoke(canvas);
            }
            checkEquals("POST_ACTION_HOLD", inputPhaseF.get(canvas).toString(),
                    "After animation finishes, enters POST_ACTION_HOLD");
            check(!((String) getLastSentence.invoke(canvas)).isEmpty(),
                    "Plain outcome sentence present during POST_ACTION_HOLD");
            // Still holding after 1.40s (< 1.55s).
            for (int i = 0; i < 28; i++) {
                lastTickF.setLong(canvas, System.nanoTime() - 50_000_000L);
                tick.invoke(canvas);
            }
            checkEquals("POST_ACTION_HOLD", inputPhaseF.get(canvas).toString(),
                    "POST_ACTION_HOLD keeps message visible for >= 1.5s");
            // Finishes hold and moves to ENEMY_BANNER (player just acted).
            for (int i = 0; i < 5; i++) {
                lastTickF.setLong(canvas, System.nanoTime() - 50_000_000L);
                tick.invoke(canvas);
            }
            checkEquals("ENEMY_BANNER", inputPhaseF.get(canvas).toString(),
                    "Enemy turn begins at ENEMY_BANNER");

            // 4. Enemy turn steps cleanly through BANNER -> ACTOR -> TELEGRAPH -> ANIMATING,
            //    blocking Escape and keeping selection cleared.
            java.lang.reflect.Field selF = arena.ui.ArenaCanvas.class.getDeclaredField("selectedHeroIndex");
            selF.setAccessible(true);
            handleKey.invoke(inputObj, java.awt.event.KeyEvent.VK_ESCAPE);
            checkEquals("ENEMY_BANNER", inputPhaseF.get(canvas).toString(),
                    "Escape does not affect ENEMY_BANNER");
            handleClick.invoke(inputObj, 640, 360);
            checkEquals("ENEMY_ACTOR", inputPhaseF.get(canvas).toString(),
                    "Click advances ENEMY_BANNER to ENEMY_ACTOR");
            checkEquals(-1, selF.getInt(canvas), "Player selection stays cleared during enemy turn");
            handleKey.invoke(inputObj, java.awt.event.KeyEvent.VK_SPACE);
            checkEquals("ENEMY_TELEGRAPH", inputPhaseF.get(canvas).toString(),
                    "Space advances ENEMY_ACTOR to ENEMY_TELEGRAPH");
            handleClick.invoke(inputObj, 640, 360);
            checkEquals("ANIMATING", inputPhaseF.get(canvas).toString(),
                    "Click advances ENEMY_TELEGRAPH to ANIMATING");
            Object enemyAnim = getAnim.invoke(animObj);
            double eDur = durF.getDouble(enemyAnim);
            check(Math.abs(eDur - 0.78) < 0.001 || Math.abs(eDur - 0.95) < 0.001,
                    "Enemy attack animation restored to original length (got " + eDur + ")");
        } catch (Exception ex) {
            check(false, "Turn pacing test threw exception: " + ex);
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
