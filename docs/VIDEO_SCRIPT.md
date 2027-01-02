# Elemental Arena — Video Presentation Script (5–6 Minutes)

Total target time: **5 min 50 s**. Record with **both human voices** (Issam Chatbouri and Mohamed Dhia Abidi) speaking naturally in your own words — **do not use AI narration or silent recordings**.

Upload the final video to **Google Drive** and set sharing to **"Anyone with the link — Viewer"**.

---

## 0:00 – 0:30 | Introduction & Architecture (30 s — Issam)
- Introduce **Elemental Arena**: pure Java 17+, zero external libraries, Swing/Java2D GUI + Console mode, **no Singleton**.
- Name the team and class (Issam Chatbouri and Mohamed Dhia Abidi — ING-INF D, third year, Design Patterns 2026–2027).
- Design goal: keep rules strictly out of `arena.ui` (zero AWT/Swing imports outside UI).
- Show the package overview (`model`, `composite`, `factory`, `state`, `decorator`, `strategy`, `game`, `ui`).

## 0:30 – 1:40 | Live Demo (70 s — Dhia)
- Launch `./build.sh` (or `build.bat` on Windows).
- Show the Start screen over the **unified twilight backdrop** using the bundled **Caveat Brush (OFL)** font everywhere; note the top-left **Sound (M)** / **M** key mute toggle for the synthesized ambient track.
- Pick **Hard** + **Fire** and point out the **2.5 s intro**: `FIRE vs ICE` banner → coin toss showing who moves first → `FIGHT!` (click or `Space` skips any timed pause).
- Equip **Sharp Weapon (+8 ATK)** and **Shield (−8 DMG)** on the same Warrior — show both `EQUIPPED` stamps, shield dome, and blade sparkle.
- Perform a **Single Attack** to inflict **Burning**: highlight that the popup reports **30** attack damage separately from the **14** burn tick (via `ActionResult`, no log parsing in the UI) and stays visible for **`1.55 s`**.
- Briefly show the **staged enemy turn**: `"Enemy's turn"` (`0.8 s`) → actor highlight ring (`0.5 s`) → move name + target marker (`0.8 s`) → attack animation (`0.78 s` Strike / `0.95 s` Storm).
- Briefly mention `ConsoleGame` (Easy/Hard, clean `Ctrl+D` exit).

## 1:40 – 2:25 | Pattern 1: Composite (45 s — Issam)
- **Show**: `Combatant.java`, `Hero.java`, `Team.java`, `BattleEngine.performTeamAttack`.
- **Problem**: Storm damage, HP checks, and turn lifecycle apply to both one fighter and a whole team, while role/weapon/state belong only to individual heroes.
- **Implementation**: Narrowed `Combatant` holds only shared operations; `Hero extends Combatant` holds fighter-only operations; `Team` aggregates `List<Hero>` and `performTeamAttack` calls `enemyComposite.takeDamage(halfDamage)`.
- **Benefit**: Zero `instanceof` checks and zero dummy `null`-returning methods on `Team`.
- **Trade-off**: `Team` holds `List<Hero>` (1-level Composite), so it cannot nest sub-`Team` squads without refactoring `Team` and callers expecting `Hero`.

## 2:25 – 3:10 | Pattern 2: Abstract Factory (45 s — Dhia)
- **Show**: `FactionFactory.java`, `FireFactory.java`, `IceFactory.java`, `FactionRegistry.java`, `ThemeColors.java`.
- **Problem**: Each faction needs a matching family (Warrior, Mage, weapons, `ElementalEffect`, and colors/text) without scattered faction conditionals causing mismatches.
- **Implementation**: `FactionFactory` defines the family contract, `FireFactory`/`IceFactory` build matching objects with pure RGB `FactionTheme` records, and `FactionRegistry` resolves factories loudly (throwing on `null` or unknown factions).
- **Benefit**: Guarantees consistent faction gear and themes while keeping `java.awt.Color` strictly inside `arena.ui.ThemeColors`.
- **Trade-off**: Adding a 3rd faction still requires touching `Faction.java`, `FactionRegistry.java`, `ArenaOverlays.java`, `ArenaInputController.java`, and `ConsoleGame.java` (not just adding one factory).

## 3:10 – 3:55 | Pattern 3: State (45 s — Issam)
- **Show**: `FighterState.java`, `NormalState.java`, `BurningState.java`, `FrozenState.java`.
- **Problem**: Boolean flags (`isBurning`, `isFrozen`, `burnTurns`) allow contradictory states and spread status conditionals across combat methods.
- **Implementation**: `Fighter` holds one `FighterState` object; each state implements `canAct`, `onTurnStart`, `onTurnEnd`, `applyBurn`, and `applyFreeze` and transitions itself via `self.setState(...)`. `Burning` ticks `14` DMG × 2 turns; `Frozen` skips a turn and sets thaw immunity.
- **Benefit**: Impossible combined states are eliminated, with zero `if/else` or `switch` on state types outside `arena.state` (`HeroRenderer` uses map lookups).
- **Trade-off**: There is no `DefeatedState` class — `Defeated` is an `isAlive()` HP check — and reading the full transition flow spans three small state classes.

## 3:55 – 4:40 | Pattern 4: Decorator (45 s — Dhia)
- **Show**: `FighterDecorator.java`, `SharpWeaponDecorator.java`, `ShieldDecorator.java`, `Hero.estimateDamage`.
- **Problem**: Fighters need optional `+8 ATK` and `−8 DMG` bonuses in either order, surviving damage and state changes, without `2^N` subclass explosion.
- **Implementation**: `team.replaceMember(...)` wraps the `Hero` dynamically. `onTurnStart()` passes `this` (the outermost decorator) as `self`, so burn ticks (`14`) travel through `ShieldDecorator` and deal `6`. `Hero.estimateDamage(int)` applies reductions polymorphically.
- **Benefit**: Stackable bonus behavior stays isolated in ~35-line classes and works in any wrapping order.
- **Trade-off**: `hasSharpWeapon()` and `hasShield()` live on `Hero`, so the component interface knows about those two concrete bonuses; adding a third bonus requires editing `Hero`, `Fighter`, `FighterDecorator`, `BattleEngine`, `ConsoleGame`, `ArenaHud`, and `HeroRenderer`.

## 4:40 – 5:25 | Pattern 5: Strategy (45 s — Issam)
- **Show**: `BattleView.java`, `AIStrategy.java`, `RandomStrategy.java`, `TacticalStrategy.java`, `ComputerAI.java`.
- **Problem**: Supporting Easy and Hard AI in both GUI and Console mode with repeatable tests would bloat `ComputerAI` with `if (difficulty == HARD)` branches.
- **Implementation**: `AIStrategy` reads a small read-only `BattleView` interface implemented by `BattleEngine` (breaking the `arena.game <-> arena.strategy` cycle), uses `Hero.estimateDamage(int)` (no `ShieldDecorator` import), and swaps inside `ComputerAI` with injectable `Random`.
- **Benefit**: AI algorithms are decoupled from the engine, UI, and concrete decorators, and new difficulties need no `BattleEngine` edits.
- **Trade-off**: Adds a small extra interface (`BattleView`), and `TacticalStrategy`'s heuristics still yield deterministic mirror matches where the first mover wins.

## 5:25 – 5:50 | Tests, Balance & Conclusion (25 s — Dhia)
- **Show**: `./build.sh --test` output (**239 passed, 0 failed**, covering `ActionResult` separation and staged intro/enemy-turn/skip-pause timing).
- **Balance (transparent summary)**: Random start + `BURN = 14` gives **50.99% Fire / 49.01% Ice** across 10,000 seeded `RandomStrategy` matches per starting order (avg **12.10 turns**), though the first mover still wins ~**63–65%** (and **100%** in `TacticalStrategy` mirrors: 7 turns Fire first, 11 turns Ice first).
- **Close**: Thank the professor and invite questions.
