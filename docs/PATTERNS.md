# Design Patterns in Elemental Arena

Elemental Arena applies **five** Gang of Four design patterns — **Composite**, **Abstract Factory**, **State**, **Decorator**, and **Strategy** — and intentionally uses **no Singleton**. All game logic lives outside `arena.ui`, with zero Swing/AWT dependencies in the engine, models, patterns, or AI.

---

## 1. Composite Pattern

### Concrete Problem
A **Team Attack (Storm)** damages every living enemy at once, while turn lifecycle methods (`onTurnStart`, `onTurnEnd`) and alive/HP checks apply to both individual heroes and entire teams. At the same time, widening `Combatant` with hero-only methods (`getRole`, `getWeapon`, `getState`, `setState`) would force `Team` to return `null` and keep empty dummy methods.

### Why It Fits
The narrowed `Combatant` interface contains strictly operations valid for **both** a single fighter and a team (`getName`, `getFaction`, `getHp`, `getMaxHp`, `isAlive`, `canAct`, `takeDamage`, `onTurnStart`, `onTurnEnd`). Individual-only capabilities live on `Hero extends Combatant`, keeping the Composite honest with no `null` returns, no dummy methods, and no `instanceof` checks.

### Rejected Alternative
- **Manual loops in `BattleEngine` (no Composite)**: Every group attack, HP check, and turn-start/end pass would have to iterate team lists manually, coupling the engine to `Team`'s internal structure.
- **Wide "transparent" `Combatant`**: Tried earlier; forced `Team` to implement dummy `getRole() -> null`, `getWeapon() -> null`, `getState() -> null`, and an empty `setState(...)`.

### GoF Roles
- **Component**: `arena.composite.Combatant` (interface)
- **Leaf Specialization**: `arena.composite.Hero` (`extends Combatant`)
- **Leaf**: `arena.composite.Fighter` (and `arena.decorator.FighterDecorator`)
- **Composite**: `arena.composite.Team` (holds `List<Hero>`)

### Real Code Excerpt (`src/arena/game/BattleEngine.java`)
```java
// Composite pattern in action: treat the entire Team as a single Combatant.
Combatant enemyComposite = enemy;
int totalActualDamage = enemyComposite.takeDamage(halfDamage);
```

### Qualities Improved & Future-Change Example
- **Modularity & Separation of responsibilities**: `Team` owns aggregation; `BattleEngine` calls one method (`enemyComposite.takeDamage(halfDamage)`).
- **Maintainability**: Eliminates dummy methods and impossible `null` returns on `Team`.
- **Current scope (honest limitation)**: `Team` holds `List<Hero>` rather than `List<Combatant>`, so this is a **1-level Composite** (it cannot nest sub-`Team` squads without refactoring `Team` and callers expecting `Hero`). While `performTeamAttack(...)` handles any team size, the UI (`ArenaCanvas`, `ArenaAnimator`, `ArenaInputController`) currently assumes 2 heroes per side.

### Honest Trade-off
Splitting `Combatant` and `Hero` adds one extra interface (`Hero`), and `Team` exposes `List<Hero>` instead of `List<Combatant>` so callers needing attack/state/bonuses don't have to downcast — at the cost of preventing nested sub-`Team`s.

---

## 2. Abstract Factory Pattern

### Concrete Problem
Each team needs a matching family of objects: **Warrior**, **Mage**, **elemental weapons**, **elemental effect** (Burn vs Freeze), and **UI theme data** (colors, particle direction, card descriptions). Scattering `if (faction == Faction.FIRE)` checks across the engine and UI makes mismatches easy and adding a third faction painful.

### Why It Fits
`FactionFactory` defines one creation contract for the entire faction family, and `FactionRegistry` maps each `Faction` to its factory in a single place (throwing `IllegalArgumentException` for `null` or unregistered factions instead of silently falling back to Ice).

### Rejected Alternative
- **Direct `switch (faction)` in `BattleEngine` and `if (isFire)` in `ArenaCanvas` / `HeroRenderer`**: Previously scattered over a dozen faction conditionals across UI and engine code; easy to leave one branch outdated when adding a new element.

### GoF Roles
- **Abstract Factory**: `arena.factory.FactionFactory`
- **Concrete Factories**: `arena.factory.FireFactory`, `arena.factory.IceFactory`
- **Registry / Selector**: `arena.factory.FactionRegistry`
- **Abstract/Concrete Products**: `Fighter`, `Weapon`, `ElementalEffect`, `FactionTheme` (pure RGB record — zero AWT/Swing types outside `arena.ui`)

### Real Code Excerpt (`src/arena/game/BattleEngine.java`)
```java
FactionFactory playerFactory = createFactory(playerFaction);   // delegates to FactionRegistry
FactionFactory computerFactory = createFactory(computerFaction);
this.playerTeam = buildTeam("Player (" + playerFaction.getDisplayName() + ")", playerFactory);
this.computerTeam = buildTeam("Computer (" + computerFaction.getDisplayName() + ")", computerFactory);
```

### Qualities Improved & Future-Change Example
- **Reusability & Consistency**: Guarantees a Fire Mage never receives an Ice Wand or blue particle theme.
- **Flexibility & Extensibility**: Adding a new faction (e.g., **Lightning**) keeps `BattleEngine.buildTeam(...)`, `Team`, `ArenaHud`, and `ArenaAnimator` unchanged, though you still touch `Faction.java` (enum + `opposite()` if >2 factions), a new `LightningFactory.java`, `FactionRegistry.java`, `ArenaOverlays.java` (start buttons), `ArenaInputController.java` (click handlers), `ConsoleGame.java` (`askFaction`), and optionally `HeroRenderer.java` (custom painters; fallback painters exist). See `docs/ARCHITECTURE.md` for the full list.
- **Separation of responsibilities**: Pure `FactionTheme.Rgb` records keep `java.awt.Color` strictly inside `arena.ui.ThemeColors`.

### Honest Trade-off
Each new faction requires creating a concrete factory with all theme fields, which is slightly more boilerplate than a quick inline constructor when there are only two factions.

---

## 3. State Pattern

### Concrete Problem
A fighter's rules change completely depending on whether it is **Normal**, **Burning** (14 damage at start of next 2 turns — changed from 6 to 14 during balancing), or **Frozen** (cannot act on its next turn, then thaws with temporary freeze immunity). Only **one state** may be active at a time.

### Why It Fits
Each state class encapsulates its own `canAct()`, `onTurnStart(Hero self)`, `onTurnEnd(Hero self)`, `applyBurn(Hero self)`, and `applyFreeze(Hero self)` behavior and performs its own transitions. There is zero `if/else` or `switch` on state types anywhere outside `arena.state` — `HeroRenderer` uses `Map<String, ...>` lookups for status icons, badge colors, and overlays.

### Rejected Alternative
- **Boolean flags on `Fighter` (`isBurning`, `isFrozen`, `burnTurns`, `justThawed`)**: Allows contradictory combinations (e.g., simultaneously Burning and Frozen) and bloats every combat method with nested conditionals.

### GoF Roles
- **State**: `arena.state.FighterState`
- **Concrete States**: `arena.state.NormalState`, `arena.state.BurningState`, `arena.state.FrozenState`
- **Context**: `arena.composite.Fighter` (holds `private FighterState state`)

### Real Code Excerpt (`src/arena/state/BurningState.java`)
```java
@Override
public String onTurnStart(Hero self) {
    int actualDamage = self.takeDamage(BURN_DAMAGE);
    remainingTurns--;
    if (!self.isAlive()) {
        return self.getName() + " takes " + actualDamage + " burn damage and is defeated!";
    }
    if (remainingTurns <= 0) {
        self.setState(new NormalState());
        return self.getName() + " takes " + actualDamage + " burn damage. The burn fades.";
    }
    return self.getName() + " takes " + actualDamage + " burn damage (" + remainingTurns + " burn turn left).";
}
```

### Qualities Improved & Future-Change Example
- **Maintainability & Modularity**: Thaw immunity lives cleanly across `FrozenState.onTurnEnd` and `NormalState`/`BurningState.onTurnEnd`.
- **Extensibility**: Adding a **Stunned** or **Regenerating** state is one new class implementing `FighterState`, without modifying `NormalState` or `BattleEngine`.

### Honest Trade-off
There is **no `DefeatedState` class** — `Defeated` is an HP check (`Fighter.getStateName()` returns `isAlive() ? state.getName() : "Defeated"`, and `isAlive()` guards in `Fighter` stop dead heroes from acting or taking status ticks). State objects allocate small short-lived instances on each transition, and reading the full transition graph requires visiting three small classes instead of one method (addressed visually by the state diagram in `docs/ARCHITECTURE.md`).

---

## 4. Decorator Pattern

### Concrete Problem
During combat, any fighter can equip **Sharp Weapon (+8 ATK)** and **Shield (−8 incoming damage, min 0)** once each, in **either order**. Bonuses must survive both damage and state changes, and burn ticks must still pass through an outer Shield decorator (burn damage was changed from **6 to 14** so Shield reduces it from `14 → 6` rather than cancelling it to `0`).

> **Balance note (measured with `RandomStrategy` only)**: Combined over 20,000 seeded `RandomStrategy` matches (10,000 per starting order), the overall **50.99% Fire / 49.01% Ice** (~51/49) balance comes from choosing the **starting team at random**. Whoever moves first still wins about **63–65%** (`Fire first`: 64.90% Fire; `Ice first`: 62.92% Ice).
>
> **Known limitation (`TacticalStrategy` mirror)**: When `TacticalStrategy` plays **both sides** (10,000 seeded matches per starting order), the team that moves first wins **100.00%** of matches (`Fire first`: 10,000 / 10,000 in 7 turns; `Ice first`: 10,000 / 10,000 in 11 turns).

### Why It Fits
`FighterDecorator` implements `Hero` and wraps another `Hero`, forwarding calls cleanly. Equipping a bonus simply wraps the existing member inside `Team` via `replaceMember(...)`. Passing `self` unchanged through `onTurnStart(Hero self)` and `onTurnEnd(Hero self)` guarantees that `BurningState` calls `self.takeDamage(14)` on the **outermost** decorator (reducing burn to **6** with a Shield).

### Rejected Alternative
- **Subclasses for every combination (`SharpenedFighter`, `ShieldedFighter`, `SharpenedShieldedFighter`)**: Causes exponential class explosion (`2^N` subclasses for `N` bonuses) and cannot easily upgrade an existing fighter instance mid-match without copying all HP/state fields.

### GoF Roles
- **Component**: `arena.composite.Hero`
- **Base Decorator**: `arena.decorator.FighterDecorator`
- **Concrete Decorators**: `arena.decorator.SharpWeaponDecorator`, `arena.decorator.ShieldDecorator`

### Real Code Excerpt (`src/arena/decorator/FighterDecorator.java`)
```java
@Override
public List<String> onTurnStart() {
    return onTurnStart(this); // preserves outermost decorator as `self`
}

@Override
public List<String> onTurnStart(Hero self) {
    return wrapped.onTurnStart(self);
}
```

### Qualities Improved & Future-Change Example
- **Extensibility & Reusability**: Each bonus rule (and duplicate guard) is self-contained in ~35 lines, and `Hero.estimateDamage(int)` lets strategies estimate damage polymorphically without importing `ShieldDecorator`. Adding a third bonus (e.g., `PowerRingDecorator`) still requires adding its query method to `Hero`, `Fighter`, and `FighterDecorator`, plus updates to `ActionType`, `GameAction`, `BattleEngine`, `ConsoleGame`, `ArenaHud`, and `HeroRenderer` (see `docs/ARCHITECTURE.md`).
- **Maintainability**: Each bonus rule stays isolated and works regardless of wrapping order.

### Honest Trade-off
Wrapped decorators add indirection during debugging and require discipline with `self` forwarding — calling `state.onTurnStart(this)` directly inside `Fighter` would silently bypass outer decorators. In addition, the once-per-fighter bonus queries (`hasSharpWeapon()`, `hasShield()`) sit on `Hero`, so the component interface currently knows about those two concrete bonuses.

---

## 5. Strategy Pattern

### Concrete Problem
The game needs multiple computer difficulty levels — **Easy** (matches the original random-with-KO behavior) and **Hard** (prioritizes lethal Storm and highest-threat knockouts, avoids wasted Freezes on frozen/immune enemies, and equips bonuses sensibly) — selectable at runtime in both GUI and Console mode, and deterministically testable with an injectable `Random`.

### Why It Fits
`AIStrategy` isolates the decision algorithm behind one small interface (`getName()`, `chooseAction(BattleEngine)`). `ComputerAI` holds a swappable `AIStrategy`, so neither `BattleEngine`, `ArenaCanvas`, nor `ConsoleGame` contains AI heuristics.

### Rejected Alternative
- **A `Difficulty` enum with `if (difficulty == HARD)` inside `ComputerAI`**: Forces editing one growing class whenever a new AI style is added and makes testing individual strategies harder.

### GoF Roles
- **Strategy**: `arena.strategy.AIStrategy` (reads the read-only `arena.strategy.BattleView` interface implemented by `BattleEngine`, avoiding any `arena.game <-> arena.strategy` cycle)
- **Concrete Strategies**: `arena.strategy.RandomStrategy` ("Easy"), `arena.strategy.TacticalStrategy` ("Hard")
- **Context**: `arena.game.ComputerAI`

### Real Code Excerpt (`src/arena/game/ComputerAI.java`)
```java
public void setStrategy(AIStrategy strategy) {
    if (strategy == null) {
        throw new IllegalArgumentException("AI strategy cannot be null.");
    }
    this.strategy = strategy;
}

public GameAction chooseAction(BattleEngine engine) {
    return strategy.chooseAction(engine);
}
```

### Qualities Improved & Future-Change Example
- **Flexibility & Ability to evolve**: Adding a **DefensiveStrategy** or **MonteCarloStrategy** requires one new class implementing `AIStrategy` and a menu option.
- **Testability**: `RandomStrategy(new Random(seed))` and `TacticalStrategy(new Random(seed))` allow reproducible unit tests and 20,000-match balance benchmarks.

### Honest Trade-off
Adds a small package (`arena.strategy`) with four files (including `BattleView`). Strategies no longer depend on `arena.game` or concrete `ShieldDecorator` (they call `BattleView` and `Hero.estimateDamage(int)`).

---

## Why No Singleton?
A Singleton `BattleEngine` or `ComputerAI` would introduce hidden global mutable state, making it harder to reset matches, run 20,000 independent simulations in `ArenaTest`, or test multiple games safely. Instead, `ArenaCanvas`, `ConsoleGame`, and `ArenaTest` each instantiate their own engine and AI objects.
