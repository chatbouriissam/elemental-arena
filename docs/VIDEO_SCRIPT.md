# Elemental Arena — Video Presentation Script (5–6 Minutes)

Use this outline to present your project clearly, show a live match, and explain all four design patterns in your own words.

---

## 0:00 – 0:40 | Introduction & Architecture Overview
- **Say**: Introduce *Elemental Arena* — a pure Java 17 turn-based game (Fire vs Ice, human vs computer) built with Swing and zero external libraries.
- **Show**: Project folder tree in your editor or Command Prompt (`src/arena/{model, composite, factory, state, decorator, game, ui}`, `test/ArenaTest.java`, `docs/`).
- **Highlight**: Game logic in `arena.game` has **zero Swing imports**, so it runs in both Swing and Console mode and is fully unit-tested. Mention there is intentionally **no Singleton**.

## 0:40 – 1:45 | Live Demo (Swing GUI)
- **Run**: `java -cp out arena.ui.ElementalArenaFrame`
- **Demonstrate**:
  1. Choose **Fire** (or **Ice**) in the startup dialog.
  2. Equip **Sharp Weapon (+8 ATK)** on your Warrior and show the button disabling and ATK rising from 30 → 38.
  3. Equip **Shield (-8 DMG)** on the *same* fighter to show both bonuses stacking.
  4. Use a **Single Attack** to trigger **Burning** (6 damage × 2 turns) or **Frozen** (skips next turn, then thaws with immunity).
  5. Use **Storm (Team Attack)** and show both enemies taking half damage (no status effect) and the **2-turn recharge counter** appearing on the card (`READY IN 2 TURNS` → `1` → Ready).
  6. Point out the live **Battle Log** and the **Restart Match** button.

## 1:45 – 2:35 | Pattern 1: Composite
- **Show**: `Combatant.java`, `Fighter.java`, `Team.java`, and `performTeamAttack(...)` in `BattleEngine.java`.
- **Explain**:
  - `Combatant` is the common interface; `Fighter` is a leaf; `Team` is a composite holding `List<Combatant>`.
  - When a fighter executes a Team Attack, `BattleEngine` calls `enemyComposite.takeDamage(halfDamage)` — treating the entire team like one combatant!
  - Without Composite, the engine would need separate loops and special handling everywhere it acts on a group vs one fighter.

## 2:35 – 3:20 | Pattern 2: Abstract Factory
- **Show**: `FactionFactory.java`, `FireFactory.java`, `IceFactory.java`, and `buildTeam(...)` in `BattleEngine.java`.
- **Explain**:
  - Each factory creates a matching family: Warrior (80 HP, 30 ATK), Mage (60 HP, 38 ATK), and their elemental weapons.
  - `FireFactory` creates `Flame Sword` and `Pyre Staff`; `IceFactory` creates `Frost Axe` and `Glacier Wand`.
  - Guarantees no Fire fighter ever gets an Ice weapon, and adding a third faction is just adding a new factory class.

## 3:20 – 4:15 | Pattern 3: State
- **Show**: `FighterState.java`, `NormalState.java`, `BurningState.java`, `FrozenState.java`.
- **Explain**:
  - A fighter delegates `canAct()`, `onTurnStart()`, `onTurnEnd()`, `applyBurn()`, and `applyFreeze()` directly to its `FighterState` object.
  - There is **no `if/else` or `switch` on state types** anywhere else in the code — even the UI uses a `Map<String, Color>` for badge colors.
  - Highlight how **thaw immunity** works: `FrozenState.onTurnEnd()` switches back to `NormalState` and sets `freezeImmune = true`, preventing immediate re-freeze on the next enemy turn; `NormalState.onTurnEnd()` clears it after the fighter completes a normal turn.

## 4:15 – 5:05 | Pattern 4: Decorator (+ State Interaction)
- **Show**: `FighterDecorator.java`, `SharpWeaponDecorator.java`, `ShieldDecorator.java`.
- **Explain**:
  - Equipping a bonus wraps the existing `Combatant` inside a decorator and stores the wrapper in `Team` via `replaceMember(...)`.
  - Bonuses stack in either order, cannot be applied twice to the same fighter, and **survive state changes and damage** because HP and `FighterState` stay inside the underlying `Fighter`.
  - **Bonus technical point**: Show how `onTurnStart(Combatant self)` passes the **outermost** decorator reference down so `BurningState` calls `self.takeDamage(6)` through `ShieldDecorator` — reducing 6 burn damage to 0 cleanly!

## 5:05 – 5:45 | Tests, Simulation & Closing
- **Run**: `java -cp out ArenaTest`
- **Show**: `100 completed`, Fire vs Ice win rate, min/avg/max turns (~12–13 average, right in the 10–15 turn sweet spot), skipped turns, plus the UI-driven match and resize-bounds checks.
- **Interesting observation to mention**: In 100 AI-vs-AI matches, Ice wins more often than Fire because Freeze denies a full turn whereas Shield completely blocks Burn's 6 damage ticks! That's a great real result from automated simulation.
- **Close**: Summarize how the four patterns work together cleanly with `docs/UML.md` visible on screen.
