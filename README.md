# Elemental Arena

A turn-based team battle game (**Fire** vs **Ice**) built in pure **Java 17+** with a **Swing** interface, a **Console** mode, and **zero external libraries**. One human player battles against the computer.

## Game Rules
- Choose **Fire** or **Ice**; the computer takes the opposing faction.
- Each team has 2 fighters:
  - **Warrior**: 80 HP, 30 ATK
  - **Mage**: 60 HP, 38 ATK
- Teams alternate turns. On each turn, pick one living fighter that can act and choose one action:
  - **Single Attack (Strike)**: Deals full attack damage to one enemy and applies the attacker's elemental effect.
  - **Team Attack (Storm)**: Deals half attack damage (`ATK / 2`) to every living enemy via the `Combatant` Composite interface. Recharges after **2 of that team's turns** (remaining turns shown on the card; same rule for the computer). Does not apply Burn or Freeze.
  - **Sharp Weapon (Sword, +8 ATK)**: Adds +8 attack to the fighter. Usable **once per fighter**.
  - **Shield (-8 DMG)**: Reduces incoming damage by 8 (minimum 0). Usable **once per fighter**.
- Elemental effects (single attacks only):
  - **Fire** → **Burning**: target takes **6 damage** at the start of its team's next **2 turns**.
  - **Ice** → **Frozen**: target cannot act during its team's next turn. After thawing, it has temporary immunity and cannot be frozen again right away.
- Each fighter holds **one state at a time** (`Normal`, `Burning`, or `Frozen`).
- If no living fighter on a team can act, that team's turn is skipped (and frozen fighters thaw).
- Matches typically last **10 to 15 turns** in total.
- The first team with no living fighter loses.

## Design Patterns Used (Exactly Four)
1. **Composite**: `Combatant`, `Fighter`, `Team`
2. **Abstract Factory**: `FactionFactory`, `FireFactory`, `IceFactory`
3. **State**: `FighterState`, `NormalState`, `BurningState`, `FrozenState`
4. **Decorator**: `FighterDecorator`, `SharpWeaponDecorator`, `ShieldDecorator`

There is intentionally **no Singleton** in this project. See [docs/PATTERNS.md](docs/PATTERNS.md) and [docs/UML.md](docs/UML.md) for details, and [docs/VIDEO_SCRIPT.md](docs/VIDEO_SCRIPT.md) for a presentation outline.

## Project Structure
```text
src/arena/
  model/      Faction, FighterRole, Weapon, ActionType, GameAction
  composite/  Combatant, Fighter, Team
  factory/    FactionFactory, FireFactory, IceFactory
  state/      FighterState, NormalState, BurningState, FrozenState
  decorator/  FighterDecorator, SharpWeaponDecorator, ShieldDecorator
  game/       BattleEngine, ComputerAI, ConsoleGame   (no Swing imports)
  ui/         ElementalArenaFrame, ArenaCanvas, HeroRenderer   (Java2D full-screen UI)
test/
  ArenaTest.java
docs/
  PATTERNS.md
  UML.md
  VIDEO_SCRIPT.md
```

## How to Compile and Run (Windows Command Prompt)

Open **Command Prompt (`cmd`)** in the project root folder.

### 1. Compile the whole project and tests
```cmd
mkdir out 2>nul
javac -d out src\arena\model\*.java src\arena\composite\*.java src\arena\factory\*.java src\arena\state\*.java src\arena\decorator\*.java src\arena\game\*.java src\arena\ui\*.java test\ArenaTest.java
```

### 2. Run the Swing GUI
```cmd
java -cp out arena.ui.ElementalArenaFrame
```

### 3. Run the Console Mode
```cmd
java -cp out arena.game.ConsoleGame
```

### 4. Run the Tests (includes 100-match simulation)
```cmd
java -cp out ArenaTest
```
