# Elemental Arena — Architecture Guide

## Layers and Responsibilities

| Package | Responsibility | Depends On | Swing / AWT? |
| :--- | :--- | :--- | :---: |
| `arena.model` | Immutable value types and core contracts: `Faction`, `FighterRole`, `Weapon`, `ActionType`, `GameAction`, `ElementalEffect`, `FactionTheme`. | `arena.composite.Hero` (signature only for `Weapon` / `ElementalEffect`) | No |
| `arena.composite` | Component hierarchy: `Combatant` (shared), `Hero` (individual), `Fighter` (leaf), `Team` (composite). | `arena.model`, `arena.state` | No |
| `arena.state` | Fighter condition state machine: `FighterState`, `NormalState`, `BurningState`, `FrozenState`. | `arena.composite.Hero` | No |
| `arena.decorator` | Runtime bonus wrappers: `FighterDecorator`, `SharpWeaponDecorator`, `ShieldDecorator`. | `arena.composite.Hero`, `arena.model`, `arena.state` | No |
| `arena.factory` | Faction object family & lookup: `FactionFactory`, `FireFactory`, `IceFactory`, `FactionRegistry`. | `arena.composite`, `arena.model` | No |
| `arena.strategy` | Swappable AI decision algorithms and read-only battle view: `BattleView`, `AIStrategy`, `RandomStrategy`, `TacticalStrategy`. | `arena.composite`, `arena.model` | No |
| `arena.game` | Rules engine, structured turn outcomes, turn lifecycle, battle log, AI context, and console frontend (`BattleEngine`, `ActionResult`, `ComputerAI`, `ConsoleGame`). | `arena.model`, `arena.composite`, `arena.factory`, `arena.decorator`, `arena.strategy` | No |
| `arena.ui` | Full-screen Swing/Java2D frontend and synthesized audio split into focused classes: `ElementalArenaFrame`, `ArenaCanvas`, `ArenaAnimator`, `ArenaAudio`, `ArenaHud`, `ArenaOverlays`, `ArenaInputController`, `HeroRenderer`, `ThemeColors`, `UiFonts`, `UiState`. | `arena.game`, `arena.strategy`, `arena.factory`, `arena.composite`, `arena.model` | Yes |

### Split UI Responsibilities (`arena.ui`)
- **`ElementalArenaFrame`**: Hosts `ArenaCanvas` inside a maximized `JFrame` (`1280×720` default, `820×520` minimum) and starts/stops `ArenaAudio` on window open/close.
- **`ArenaCanvas`**: Thin orchestrator running the 16 ms loop timer, staged match intro (`FIRE vs ICE` + coin toss + `FIGHT!`), staged enemy turns (`0.8 s` banner → `0.5 s` actor ring → `0.8 s` move & target telegraph → attack animation), `1.55 s` post-action hold, caching neutral/battle unified twilight backdrops in `BufferedImage` layers (with soft baked hero-side glows), calling `Toolkit.getDefaultToolkit().sync()` after repaints, and delegating to helpers.
- **`ArenaAnimator`**: Unified twilight motes, burst particles, floating combat numbers, hit flashes, defeat fades, smooth HP interpolation, camera shake, and active attack animation timing (reuses strokes, alpha composites, unclipped circular wave gradient, and scratch shapes).
- **`ArenaAudio`**: Synthesizes a 16-second seamlessly looping D-Dorian ambient track via `javax.sound.sampled` on a background daemon thread; gracefully degrades without an audio device and supports smooth mute ramping (`M` key / corner button).
- **`ArenaHud`**: Match intro coin-toss overlay, guiding banner, plain-English event pill, corner Restart and Mute buttons, and four action cards querying `BattleEngine.isActionAllowed(...)` (caches fonts and strokes by scale).
- **`ArenaOverlays`**: Start screen (faction + Easy/Hard difficulty selection) and Game Over screen (Play Again / Switch Faction) with cached fonts and strokes.
- **`ArenaInputController`**: Mouse hover, click hit-testing, `M` mute toggle, click/`Space` pause skipping (blocking non-skip input during enemy turns), Escape cancellation, and cursor updates.
- **`HeroRenderer`**: Procedural Java2D character sprites, weapon/helm painters indexed by `FactionTheme.key()`, status overlays, shield dome, and overhead HP/status HUD (reuses gradients, fonts, strokes, and hit-flash sprite buffer).
- **`UiFonts`**: Loads the single bundled OFL `Caveat Brush` font (`/fonts/CaveatBrush-Regular.ttf`) for all text inside the game window so Windows and Linux render identically (with `SansSerif` fallback only if the resource cannot be loaded).
- **`ThemeColors`**: Converts framework-independent `FactionTheme.Rgb` values into `java.awt.Color`.
- **`UiState`**: Shared `ScreenMode` and `InputPhase` enums (`INTRO`, `CHOOSE_HERO`, `CHOOSE_POWER`, `CHOOSE_TARGET`, `ENEMY_BANNER`, `ENEMY_ACTOR`, `ENEMY_TELEGRAPH`, `ANIMATING`, `POST_ACTION_HOLD`).

---

## High-Level Class Diagram

See [docs/UML.md](UML.md) for the complete UML class diagram with all fields, methods, and relationships.

```mermaid
classDiagram
    class Combatant {
        <<interface>>
        +getName() String
        +getFaction() Faction
        +getHp() int
        +getMaxHp() int
        +isAlive() boolean
        +canAct() boolean
        +takeDamage(amount int) int
        +onTurnStart() List~String~
        +onTurnEnd() List~String~
    }
    class Hero {
        <<interface>>
        +getAttack() int
        +estimateDamage(amount int) int
        +getState() FighterState
        +hasSharpWeapon() boolean
        +hasShield() boolean
        +getTeamAttackCooldown() int
        +applyBurn(self Hero) String
        +applyFreeze(self Hero) String
        +onTurnStart(self Hero) List~String~
        +onTurnEnd(self Hero) List~String~
    }
    class Fighter
    class Team
    class FighterDecorator {
        <<abstract>>
        #wrapped Hero
    }
    class FactionFactory {
        <<interface>>
    }
    class FighterState {
        <<interface>>
    }
    class BattleView {
        <<interface>>
    }
    class AIStrategy {
        <<interface>>
    }

    Combatant <|-- Hero
    Combatant <|.. Team
    Team o-- Hero
    Hero <|.. Fighter
    Hero <|.. FighterDecorator
    FighterDecorator o-- Hero
    Fighter o-- FighterState
    BattleEngine o-- Team
    BattleView <|.. BattleEngine
    BattleEngine ..> FactionFactory
    AIStrategy ..> BattleView
    ComputerAI o-- AIStrategy
```

---

## Sequence Diagrams

### 1. Single Attack (with Elemental Effect)
```mermaid
sequenceDiagram
    actor Player
    participant Engine as BattleEngine
    participant Attacker as Hero (actor)
    participant Target as Hero (target / decorators)
    participant Weapon as Weapon
    participant Effect as ElementalEffect
    participant State as FighterState

    Player->>Engine: executeAction(GameAction.singleAttack(i, j))
    Engine->>Engine: isActionAllowed(i, SINGLE_ATTACK)
    Engine->>Attacker: getAttack()
    Engine->>Target: takeDamage(rawDamage)
    Note over Target: ShieldDecorator subtracts 8 if present
    alt Target still alive
        Engine->>Attacker: getWeapon()
        Engine->>Weapon: applySingleAttackEffect(target)
        Weapon->>Effect: apply(target)
        Effect->>Target: applyBurn() / applyFreeze()
        Target->>State: applyBurn(outerSelf) / applyFreeze(outerSelf)
        State-->>Target: setState(BurningState / FrozenState)
    end
    Engine->>Engine: finishCurrentTurn()
```

### 2. Storm (Team Attack via Composite)
```mermaid
sequenceDiagram
    actor Player
    participant Engine as BattleEngine
    participant Attacker as Hero (actor)
    participant Team as Team (as Combatant)
    participant Member1 as Hero 0
    participant Member2 as Hero 1

    Player->>Engine: executeAction(GameAction.teamAttack(i))
    Engine->>Engine: isActionAllowed(i, TEAM_ATTACK)
    Engine->>Attacker: getAttack() / 2
    Engine->>Attacker: markTeamAttackUsed()
    Note over Attacker: Sets cooldown = 2 turns
    Engine->>Team: enemyComposite.takeDamage(halfDamage)
    Team->>Member1: takeDamage(halfDamage) (if alive)
    Team->>Member2: takeDamage(halfDamage) (if alive)
    Team-->>Engine: totalActualDamage
    Engine->>Engine: finishCurrentTurn()
```

### 3. Turn Lifecycle with Burning and Frozen
```mermaid
sequenceDiagram
    participant Engine as BattleEngine
    participant Team as Active Team
    participant BurnHero as Shielded Burning Hero
    participant Shield as ShieldDecorator
    participant BurnState as BurningState
    participant FrozenHero as Frozen Hero
    participant FrozenState as FrozenState

    Engine->>Team: onTurnStart()
    Team->>BurnHero: onTurnStart()
    BurnHero->>Shield: onTurnStart(shieldOuterSelf)
    Shield->>BurnState: onTurnStart(shieldOuterSelf)
    BurnState->>Shield: takeDamage(14)
    Note over Shield: Reduces 14 - 8 = 6 damage
    Shield-->>BurnState: actualDamage (6)
    Team->>FrozenHero: onTurnStart()
    FrozenHero->>FrozenState: onTurnStart(self)
    FrozenState-->>Team: "is Frozen and cannot act this turn."
    Engine->>Team: canAct()?
    alt No living hero can act
        Engine->>Team: onTurnEnd()
        Team->>FrozenHero: onTurnEnd()
        FrozenHero->>FrozenState: onTurnEnd(self)
        FrozenState-->>FrozenHero: setState(NormalState), setFreezeImmune(true)
        Engine->>Team: tickTeamAttackCooldown()
        Note over Engine: Turn skipped — switches to opponent
    end
```

---

## Fighter State Diagram

> **Note:** `Defeated` is **not** a `FighterState` class — it is an HP check (`Fighter.getStateName()` returns `isAlive() ? state.getName() : "Defeated"`, and `isAlive()` guards in `Fighter` prevent defeated heroes from acting or taking status ticks).

```mermaid
stateDiagram-v2
    [*] --> Normal
    Normal --> Burning: Fire single attack (applyBurn)
    Normal --> Frozen: Ice single attack (if not freezeImmune)
    Normal --> Normal: Ice single attack while freezeImmune (resists)
    Normal --> Normal: onTurnEnd clears freezeImmune

    Burning --> Burning: Turn start with 1 turn left (14 dmg)
    Burning --> Burning: Fire single attack refreshes 2 turns
    Burning --> Frozen: Ice single attack (if not freezeImmune)
    Burning --> Normal: Turn start finishes 2nd burn tick

    Frozen --> Normal: onTurnEnd (sets freezeImmune = true)
    Frozen --> Burning: Fire single attack thaws & burns
    Frozen --> Frozen: Ice single attack (already Frozen)

    Normal --> Defeated: HP reaches 0
    Burning --> Defeated: HP reaches 0 (hit or burn tick)
    Frozen --> Defeated: HP reaches 0
    Defeated --> [*]
```

---

## Extension Guide (Exact Files to Edit)

### Add a New Faction (e.g., Lightning)
1. Add the enum constant in `src/arena/model/Faction.java` (and update `opposite()` if supporting more than 2 factions).
2. Create `src/arena/factory/LightningFactory.java` implementing `arena.factory.FactionFactory` (fighters, weapons, `ElementalEffect`, and pure `FactionTheme`).
3. Register it in `src/arena/factory/FactionRegistry.java` (`register(new LightningFactory());`).
4. Add its start-screen button in `src/arena/ui/ArenaOverlays.java` (`startIceBtn` / `startFireBtn` currently hardcode `Faction.ICE` and `Faction.FIRE`).
5. Handle clicks on the new button in `src/arena/ui/ArenaInputController.java` (currently hardcodes `Faction.ICE` and `Faction.FIRE`).
6. Add the choice in `src/arena/game/ConsoleGame.java` (`askFaction` currently prompts only `1 = Fire, 2 = Ice`).
7. Optionally add custom weapon/helm/emblem painters for its `theme.key()` in `src/arena/ui/HeroRenderer.java` (fallback painters exist).
8. Optionally change the default `playerFaction` in `src/arena/ui/ArenaCanvas.java` (defaults to `Faction.ICE`).
9. `BattleEngine.buildTeam(...)`, `Team`, `ArenaHud`, and `ArenaAnimator` require **zero changes**.

### Add a New Status State (e.g., Poisoned)
1. Create `src/arena/state/PoisonedState.java` implementing `arena.state.FighterState`.
2. Trigger it from the relevant `ElementalEffect` or `Hero` method (`applyPoison(Hero self)`).
3. Add an icon and color entry in `STATUS_PAINTERS`, `STATUS_BG_COLORS`, and `STATUS_OVERLAYS` in `src/arena/ui/HeroRenderer.java`.
4. `BattleEngine` and `Team` require **zero changes**.

### Add a New Bonus Decorator (e.g., Life Steal or Power Ring)
1. Create `src/arena/decorator/PowerRingDecorator.java` extending `arena.decorator.FighterDecorator`.
2. Add the action constant to `src/arena/model/ActionType.java` and factory helper to `src/arena/model/GameAction.java`.
3. Add a `hasPowerRing()` query to `src/arena/composite/Hero.java`, `src/arena/composite/Fighter.java`, and `src/arena/decorator/FighterDecorator.java`.
4. Wire the action case in `src/arena/game/BattleEngine.java` (`isActionAllowed(...)` and `executeAction(...)`).
5. Expose the action in `src/arena/game/ConsoleGame.java` (`askPlayerAction`).
6. Add a card entry/icon in `src/arena/ui/ArenaHud.java` and `src/arena/ui/HeroRenderer.java`.

### Add a New AI Strategy (e.g., Defensive)
1. Create `src/arena/strategy/DefensiveStrategy.java` implementing `arena.strategy.AIStrategy`.
2. Expose it in `src/arena/game/ConsoleGame.java` (`askDifficulty`) and `src/arena/ui/ArenaOverlays.java` + `ArenaInputController.java`.
3. `BattleEngine` and `ComputerAI` require **zero changes**.
