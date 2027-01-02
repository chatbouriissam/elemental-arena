# Elemental Arena

A turn-based 2v2 elemental battle game (**Fire** vs **Ice**) built in pure **Java 17+** with a full-screen **Swing/Java2D** battlefield, a **Console** mode, and **zero external libraries**. Players face a computer opponent with selectable **Easy** and **Hard** AI strategies while five classic Gang of Four design patterns — **Composite**, **Abstract Factory**, **State**, **Decorator**, and **Strategy** — keep the architecture modular, extensible, and strictly separated from the UI.

![Elemental Arena title screen with faction and difficulty selection](docs/screenshots/01-title.png)

## Team
- **Issam Chatbouri**
- **Mohamed Dhia Abidi**
- **Class**: ING-INF D (third-year engineering, Design Patterns module, 2026–2027)

## Features
- **Choose your faction**: Play as **Fire** (Burning damage over time) or **Ice** (Freeze stun with thaw immunity); the computer takes the opposing faction.
- **Selectable AI difficulty** (GUI and Console): **Easy** (`RandomStrategy`) or **Hard** (`TacticalStrategy`).
- **Random starting team** with injectable `java.util.Random` for deterministic tests and simulations.
- **Full-screen animated Java2D UI**: unified seamless twilight backdrop with cached neutral/battle layers, soft hero-side faction glows, ambient twilight motes, hero animations, silhouette hit flashes, floating combat numbers, camera shake, overhead HP bars and status icons, clickable action cards, responsive layouts, **bundled Caveat Brush (OFL)** typography everywhere, and **staged easy-to-follow turns** (2.5 s `FIRE vs ICE` + coin-toss intro, staged enemy banner/actor/telegraph, 1.55 s post-action hold, click/Space skip pause).
- **Synthesized looping background music**: calm ambient D-Dorian soundtrack synthesized in pure Java with `javax.sound.sampled` off the UI thread, with a top-left **Sound / Muted** button and **`M`** key toggle; degrades silently if no audio device is present.
- **Cross-platform builds & CI**: `build.sh` (Linux/macOS), `build.bat` (Windows), and a GitHub Actions matrix testing JDK 17 on `ubuntu-latest` and `windows-latest`.
- **Pure Java Console mode**: playable end-to-end without Swing/AWT; handles closed input (`Ctrl+D`) cleanly.
- **Zero external libraries** and **intentionally no Singleton** anywhere in the codebase.

## Screenshot Gallery

| Title Screen | Battle Start |
| :---: | :---: |
| ![Title screen with faction and difficulty selector](docs/screenshots/01-title.png) | ![Battle start screen showing both teams](docs/screenshots/02-battle-start.png) |
| *Faction and Easy/Hard difficulty selection over a clean arena backdrop.* | *Fire vs Ice matchup with random starting turn banner.* |

| Action Cards | Burning Effect |
| :---: | :---: |
| ![Action cards displayed for selected hero](docs/screenshots/03-choose-action.png) | ![Fire Warrior burning Ice Warrior](docs/screenshots/04-burning.png) |
| *Strike, Storm, Sword, and Shield cards for the selected hero.* | *Single Fire attack deals damage and applies Burning with flame visuals.* |

| Frozen Effect | Stacked Bonuses |
| :---: | :---: |
| ![Ice Mage freezing Fire Warrior](docs/screenshots/05-frozen.png) | ![Fire Warrior with both Sword and Shield equipped](docs/screenshots/06-bonuses.png) |
| *Ice attack encases the target in a crystal and skips its next turn.* | *Sharp Weapon (+8 ATK) and Shield (-8 DMG) stacked on one hero; cards marked `EQUIPPED`.* |

| Storm (Team Attack) | Victory Screen |
| :---: | :---: |
| ![Fire Mage unleashing Storm across the enemy team](docs/screenshots/07-storm.png) | ![Victory screen with rematch and faction switch buttons](docs/screenshots/08-end.png) |
| *Composite `Team.takeDamage` hits both living enemies at once with a sweeping wave.* | *End-of-match overlay with turn count, Play Again, and Switch Faction.* |

### Console Mode Transcript (Real Run)
```text
=== ELEMENTAL ARENA (Console Mode) ===
Choose your faction (1 = Fire, 2 = Ice): 1
Choose difficulty (1 = Easy, 2 = Hard): 2
Difficulty: Hard
=== Elemental Arena: Player (Fire) vs Computer (Ice) ===
Starting team: Computer (Ice)
--- Turn 1: Computer (Ice) ---
Ice Mage unleashes a Team Attack for 19 raw damage per enemy (38 total damage dealt).
--- Turn 2: Player (Fire) ---
Fire Mage attacks Ice Warrior with Pyre Staff for 38 damage (raw 38).
Ice Warrior is now Burning (14 damage at start of next 2 turns).
--- Turn 3: Computer (Ice) ---
Ice Warrior takes 14 burn damage (1 burn turn left).
Ice Mage attacks Fire Mage with Glacier Wand for 38 damage (raw 38).
Fire Mage is now Frozen (cannot act on its team's next turn).
--- Turn 4: Player (Fire) ---
Fire Mage is Frozen and cannot act this turn.
Fire Warrior attacks Ice Warrior with Flame Sword for 28 damage (raw 30).
Ice Warrior is defeated!
Fire Mage thaws out (immune to freezing on the next enemy turn).
--- Turn 5: Computer (Ice) ---
Ice Mage attacks Fire Mage with Glacier Wand for 3 damage (raw 38).
Fire Mage is defeated!
...
=== Computer (Ice) wins the battle! ===
Winner: Computer (Ice)
```

## Rules

### Fighters
| Role | HP | Base ATK | Fire Weapon | Ice Weapon |
| :--- | ---: | ---: | :--- | :--- |
| **Warrior** | 80 | 30 | Flame Sword | Frost Axe |
| **Mage** | 60 | 38 | Pyre Staff | Glacier Wand |

### Actions
| Action | Effect | Limit / Cooldown |
| :--- | :--- | :--- |
| **Single Attack (Strike)** | Full `ATK` damage to one living enemy + elemental effect | Unlimited |
| **Team Attack (Storm)** | `ATK / 2` raw damage to every living enemy (no status effect) | Recharges after **2 of that team's turns** |
| **Sharp Weapon (Sword)** | **+8 ATK** (Decorator) | Once per fighter |
| **Shield** | **−8 incoming damage**, minimum 0 (Decorator) | Once per fighter |

### Elemental States & Turn Flow
- **One state per fighter**: `Normal`, `Burning`, or `Frozen`. Applying a new effect replaces the previous one.
- **Burning (Fire)**: **14 damage** at the start of the fighter's team's next **2 turns** *(changed from 6 to 14 during balancing)*. Burn travels through the outermost decorator chain, so a Shield reduces it from **14 → 6** per tick instead of negating it completely.
- **Frozen (Ice)**: The fighter cannot act during its team's next turn. When that turn ends, it thaws back to `Normal` with temporary freeze immunity for the following enemy turn.
- **Skipped turns**: If no living fighter on the active team can act, the turn is skipped (and frozen fighters thaw).
- **Victory**: The first team with no living fighter loses.
- **Starting team**: Chosen randomly at match start (injectable `Random`).

## Install and Run

### Prerequisites
- **Linux (Arch)**:
  ```bash
  sudo pacman -Syu git jdk-openjdk
  ```
- **Linux (Debian / Ubuntu)**:
  ```bash
  sudo apt update && sudo apt install git openjdk-17-jdk
  ```
- **Windows**: Install Git and JDK 17+ (e.g., Eclipse Temurin or OpenJDK) and ensure `javac` and `java` are on your `PATH`.

### Compile & Run (Recommended Scripts)
**Linux / macOS:**
```bash
./build.sh              # compile, copy fonts into out/, and launch GUI
./build.sh --test       # compile, copy fonts, and run ArenaTest
./build.sh --console    # compile, copy fonts, and launch Console mode
```

**Windows (Command Prompt / PowerShell):**
```bat
build.bat               :: compile, copy fonts into out\, and launch GUI
build.bat --test        :: compile, copy fonts, and run ArenaTest
build.bat --console     :: compile, copy fonts, and launch Console mode
```

### Manual Commands (Linux / Git Bash)
```bash
mkdir -p out/fonts
cp resources/fonts/* out/fonts/
javac -encoding UTF-8 -d out $(find src test -name '*.java')
java -cp out arena.ui.ElementalArenaFrame
java -cp out arena.game.ConsoleGame
java -cp out ArenaTest
```

### Font & Audio Notes
- **Unified font**: All text drawn in the game window (titles, buttons, banners, descriptions, action cards, hero names, HP, damage numbers, and end screen) uses the bundled OFL **Caveat Brush** font from the classpath (`/fonts/CaveatBrush-Regular.ttf`, license in `resources/fonts/OFL.txt`) so Windows and Linux render identically. No system-specific font (such as Matisse ITC) is required or committed.
- **Background music**: Press **`M`** or click the top-left **Sound (M)** / **Muted (M)** button to toggle the synthesized ambient track. Works silently if no audio device exists.

### Turn Pacing & Skip Controls
- **Match intro (~2.5 s)**: `FIRE vs ICE` banner → animated coin toss showing who moves first → `FIGHT!`.
- **Enemy turn**: `"Enemy's turn"` banner (`0.8 s`) → highlight ring under the attacking hero (`0.5 s`) → move name + target marker on the victim (`0.8 s`) → attack animation (`0.78 s` Strike / `0.95 s` Storm).
- **After the hit**: damage popup and plain-English outcome sentence (e.g., `"Ice Mage froze your Fire Warrior for 38"`) stay visible for **`1.55 s`** before control returns.
- **Skip pause**: Click or press **`Space`** to advance the current timed pause stage — never skips the player's own choice. Other input is blocked during the enemy turn.

### Rendering Performance (Headless Offscreen Benchmark, 180 Frames)
The unified twilight sky, mountains, ground, and soft hero-side faction glows are pre-rendered into cached `BufferedImage` layers (rebuilt only on resize or faction change), fonts/strokes/gradients/alpha composites/hit-flash sprite buffer are reused across frames, and `Toolkit.getDefaultToolkit().sync()` runs after repaints.

| Resolution | Before (avg / p95 / worst) | After (avg / p95 / worst) | Speedup |
| :--- | ---: | ---: | ---: |
| **1366 × 768** | 17.02 ms / 19.22 ms / 58.29 ms | **6.04 ms** / 7.89 ms / 10.59 ms | **2.82×** |
| **1920 × 1080** | 28.62 ms / 32.16 ms / 37.84 ms | **8.55 ms** / 9.82 ms / 10.75 ms | **3.35×** |

Measured on Linux OpenJDK `21.0.13.1` using an offscreen `BufferedImage` (battle frame with action cards, Burning, Frozen, and bonuses active). `-Dsun.java2d.opengl=true` showed negligible difference in headless rendering (`9.61 ms` vs `9.88 ms` avg at 1920×1080) and is therefore not required or recommended without onscreen GL verification.

## Architecture Overview

All game logic, patterns, and AI live outside `arena.ui`. Only `arena.ui` imports `java.awt` or `javax.swing`.

```mermaid
flowchart LR
    ui["arena.ui<br/>(Swing / Java2D / Sound)"]
    game["arena.game<br/>(BattleEngine, ActionResult, ComputerAI, ConsoleGame)"]
    strategy["arena.strategy<br/>(BattleView, AIStrategy, RandomStrategy, TacticalStrategy)"]
    decorator["arena.decorator<br/>(FighterDecorator, SharpWeaponDecorator, ShieldDecorator)"]
    factory["arena.factory<br/>(FactionFactory, FireFactory, IceFactory, FactionRegistry)"]
    state["arena.state<br/>(FighterState, NormalState, BurningState, FrozenState)"]
    composite["arena.composite<br/>(Combatant, Hero, Fighter, Team)"]
    model["arena.model<br/>(Faction, FighterRole, Weapon, ActionType, GameAction, ElementalEffect, FactionTheme)"]

    ui --> game
    ui --> strategy
    ui --> factory
    ui --> composite
    ui --> model
    game --> strategy
    game --> decorator
    game --> factory
    game --> composite
    game --> model
    strategy --> composite
    strategy --> model
    decorator --> composite
    decorator --> state
    decorator --> model
    factory --> composite
    factory --> model
    composite --> state
    composite --> model
    state --> composite
```

## The Five Design Patterns

| Pattern | Concrete Problem | Main Classes | Key Benefit |
| :--- | :--- | :--- | :--- |
| **Composite** | Treat a single fighter and a whole team uniformly for HP, turn lifecycle, and Storm damage without dummy methods. | `Combatant`, `Hero`, `Fighter`, `Team` | Clean minimal `Combatant` contract; `Team.takeDamage` handles group attacks in one call. |
| **Abstract Factory** | Keep fighters, weapons, elemental effects, and UI theme data consistent per faction without `if (faction == FIRE)` scattered everywhere. | `FactionFactory`, `FireFactory`, `IceFactory`, `FactionRegistry`, `ElementalEffect`, `FactionTheme` | Guaranteed faction consistency; adding a new element means registering one new factory. |
| **State** | Model `Normal`, `Burning`, and `Frozen` behavior and transitions (including thaw immunity) with one active state at a time. | `FighterState`, `NormalState`, `BurningState`, `FrozenState` | Zero state-type `if/else` or `switch` outside `arena.state`; impossible states eliminated. |
| **Decorator** | Stack optional `+8 ATK` and `−8 DMG` bonuses dynamically in any order, once per fighter, surviving state changes and damage. | `FighterDecorator`, `SharpWeaponDecorator`, `ShieldDecorator` | Avoids subclass explosion; `self` forwarding keeps burn routed through outer Shield. |
| **Strategy** | Swap computer AI difficulty (`Easy` vs `Hard`) cleanly at runtime in both GUI and Console mode with injectable `Random`. | `AIStrategy`, `RandomStrategy`, `TacticalStrategy`, `ComputerAI` | Decouples AI algorithms from `BattleEngine` and UI; new difficulties need no engine edits. |

## Project Structure
```text
src/arena/
  model/      Faction, FighterRole, Weapon, ActionType, GameAction, ElementalEffect, FactionTheme
  composite/  Combatant, Hero, Fighter, Team
  factory/    FactionFactory, FireFactory, IceFactory, FactionRegistry
  state/      FighterState, NormalState, BurningState, FrozenState
  decorator/  FighterDecorator, SharpWeaponDecorator, ShieldDecorator
  strategy/   BattleView, AIStrategy, RandomStrategy, TacticalStrategy
  game/       BattleEngine, ActionResult, ComputerAI, ConsoleGame (no Swing/AWT)
  ui/         ElementalArenaFrame, ArenaCanvas, ArenaAnimator, ArenaAudio,
              ArenaHud, ArenaOverlays, ArenaInputController,
              HeroRenderer, ThemeColors, UiFonts, UiState      (Swing/Java2D/Sound)
resources/
  fonts/      CaveatBrush-Regular.ttf, OFL.txt
.github/
  workflows/  ci.yml                                           (ubuntu + windows JDK 17)
build.sh / build.bat
test/
  ArenaTest.java
tools/
  CaptureScreenshots.java
docs/
  ARCHITECTURE.md
  PATTERNS.md
  UML.md
  VIDEO_SCRIPT.md
  screenshots/
    01-title.png .. 08-end.png
```

## Testing and Balance Results

Run `java -cp out ArenaTest` after compiling. Current results:
- **Unit & UI tests**: **239 passed, 0 failed** (covers all 5 patterns, `ActionResult` attack-vs-burn damage separation, legal-action single source of truth, narrowed `Combatant`/`Hero` contract, `FactionRegistry`, `TacticalStrategy`, random start order, resize bounds, 10 full UI-driven matches, and staged intro/enemy-turn/skip-pause timing).
- **100-match seeded simulation** (`RandomStrategy`, alternating start): `100 completed | Fire wins: 43 | Ice wins: 57 | Turns min/avg/max: 7/12.4/18 | Skipped turns: 77`.

### Balance: Before vs After (10,000 seeded `RandomStrategy` matches per starting order)

| Version | Burn Rule | Starting Team | Fire Wins | Ice Wins | Avg Turns | Skipped Turns |
| :--- | :--- | :--- | ---: | ---: | ---: | ---: |
| **Before** | 6 DMG through Shield (Shield cancels burn to 0) | Fire first | 48.50% | 51.50% | 12.66 | 6,514 |
| **Before** | 6 DMG through Shield (Shield cancels burn to 0) | Ice first | 21.63% | 78.37% | 12.76 | 8,297 |
| **Before** | *(combined 50/50 random start)* | Random | 35.07% | 64.93% | 12.71 | — |
| **After** | **14 DMG through Shield** (Shield reduces 14 → 6) | Fire first | 64.90% | 35.10% | 11.92 | 5,395 |
| **After** | **14 DMG through Shield** (Shield reduces 14 → 6) | Ice first | 37.08% | 62.92% | 12.28 | 7,426 |
| **After** | *(combined 50/50 random start)* | Random | **50.99%** | **49.01%** | **12.10** | — |

We changed burn damage from **6 to 14** (Shield still reduces it from `14 → 6` through the outer decorator chain) and switched to a **random starting team**. **Be transparent about what this achieves:**
- The **50.99% Fire / 49.01% Ice** (~51/49) combined balance was measured with **`RandomStrategy` (random players) only**.
- Even with random players, whoever moves first still wins about **63–65%** (`Fire first`: **64.90%** Fire; `Ice first`: **62.92%** Ice), because moving first grants a natural turn-order advantage with identical team stats. Average match length is **12.10 turns**.

#### Known Limitation (`TacticalStrategy` Mirror)
When `TacticalStrategy` plays **both sides** (10,000 seeded matches per starting order, no game rule changes):
- **Fire moving first**: Fire wins **100.00%** (10,000 / 10,000; 7 turns min/avg/max).
- **Ice moving first**: Ice wins **100.00%** (10,000 / 10,000; 11 turns min/avg/max).

Because the first mover always wins under TacticalStrategy mirror play, overall fairness in `Hard` vs `Hard` depends entirely on the random starting team.

## Demo Video
`[Google Drive link to add]`

## Detailed Documentation
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — Layers, class/sequence/state diagrams, and extension guides
- [docs/PATTERNS.md](docs/PATTERNS.md) — In-depth justification for all five patterns (with trade-offs and code excerpts)
- [docs/UML.md](docs/UML.md) — Full Mermaid UML class diagram generated from the final source code
- [docs/VIDEO_SCRIPT.md](docs/VIDEO_SCRIPT.md) — 5–6 minute team presentation outline
