# Progress — Elemental Arena

## Steps Status
- [x] Step 1: Structure, `README.md`, `.gitignore`, `PROGRESS.md`, `git init`
- [x] Step 2: Model and Composite (`Combatant`, `Fighter`, `Team`)
- [x] Step 3: Abstract Factory (`FactionFactory`, `FireFactory`, `IceFactory`)
- [x] Step 4: State (`FighterState`, `NormalState`, `BurningState`, `FrozenState`)
- [x] Step 5: Decorator (`FighterDecorator`, `SharpWeaponDecorator`, `ShieldDecorator`)
- [x] Step 6: Game engine, computer AI, battle log, console mode
- [x] Step 7: Plain Java tests (`test/ArenaTest.java`) and 100-match simulation
- [x] Step 8: Swing graphical interface
- [x] Step 9: Final documentation (`README.md`, `docs/PATTERNS.md`, `docs/UML.md`, `docs/VIDEO_SCRIPT.md`)

## Current Step
UI redesign complete: replaced panel/button Swing layout with full-screen Java2D animated battlefield (`ArenaCanvas`, `HeroRenderer`, `ElementalArenaFrame`). Tested, launched, and committed.

## Decisions Made
- **Java version**: Java 17 (`javac 17.0.16`, verified by user).
- **Output directory**: Compiled `.class` files go into `out/`.
- **No external libraries**: Pure JDK + Swing for UI. Plain Java `main` test runner in `test/ArenaTest.java`.
- **No Singleton pattern** anywhere in the project.
- **UI separation**: Only `arena.ui` imports `javax.swing` / `java.awt`.
- **Shield & Burn interaction**: `ShieldDecorator` reduces all incoming damage through `takeDamage(int)` (clamped to `>= 0`). Burn ticks go through the outermost `Combatant` reference (`self.takeDamage(6)`), so a Shield cleanly absorbs burn ticks too, avoiding any special-case bypass.
- **Thaw immunity**: When a frozen fighter's turn ends (`onTurnEnd()`), `FrozenState` transitions to `NormalState` and sets `freezeImmune = true`, preventing immediate re-freezing on the opponent's next turn. After the fighter finishes a non-frozen turn (`NormalState` or `BurningState`), `onTurnEnd()` clears `freezeImmune`.
- **Stats & Match length**: Warrior `80 HP / 30 ATK`, Mage `60 HP / 38 ATK` (keeps matches averaging ~12–13 turns).
- **Storm recharge**: Cooldown of `2` of the using team's own turns (`teamAttackCooldown` + `tickTeamAttackCooldown()`), identical for player and computer; remaining turns shown on the Storm card.
- **UI fixes**: Switched clicks to `mousePressed`, expanded hero hitboxes to include overhead HUD, fixed Windows maximize ordering (`setSize` → `setLocationRelativeTo` → `setExtendedState`), separated camera shake from HUD drawing, clamped Restart/Banner/Cards/Overlay buttons strictly inside window bounds, and added state-machine recovery guards in `ArenaCanvas.tick()`.
- **Elemental replacement**: A fighter holds one state at a time. Applying a single Fire attack sets `BurningState` (2 turns, 6 damage at turn start); applying a single Ice attack sets `FrozenState` unless the target is already frozen or just thawed.
- **Transparent Composite**: `Combatant` exposes both shared combat methods and fighter metadata/bonus methods so `Team` and `FighterDecorator` work polymorphically without downcasting.
