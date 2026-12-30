# Design Patterns in Elemental Arena

This project intentionally uses **exactly four** Gang of Four design patterns and **no Singleton**. All game logic lives outside `arena.ui` so it can be tested and run without Swing.

---

## 1. Composite Pattern

### Problem
A **Team Attack** must deal damage to an entire opposing team, while a **Single Attack** targets one fighter. Without a common abstraction, the engine would need separate loops and special cases for attacking a group versus attacking an individual.

### Classes
- **Component**: `arena.composite.Combatant` (interface)
- **Leaf**: `arena.composite.Fighter`
- **Composite**: `arena.composite.Team`

`Team` holds a `List<Combatant>`. Calling `takeDamage(int)` on a `Team` forwards the call to every living member. In `BattleEngine.performTeamAttack(...)`, the engine assigns `Combatant enemyComposite = enemy;` and calls `enemyComposite.takeDamage(halfDamage)`.

### Benefit
- Both individual fighters and entire teams share one uniform `Combatant` interface.
- `Team` naturally aggregates `getHp()`, `getMaxHp()`, `getAttack()`, `isAlive()`, `canAct()`, `onTurnStart()`, and `onTurnEnd()`.
- This project uses the **transparent Composite** style: `Combatant` also exposes fighter-level methods (like `hasShield()` and `getBonusSummary()`) so `Team` and `FighterDecorator` work together without downcasting.

### What Would Be Harder Without It
`BattleEngine` would have to manually loop through enemy members, filter living ones, accumulate damage, and duplicate turn-start/turn-end iteration logic for every group operation. Adding nested squads or summons later would require rewriting the engine.

---

## 2. Abstract Factory Pattern

### Problem
Each team needs a **consistent family** of objects: a Warrior, a Mage, and matching elemental weapons. Mixing a Fire Mage with an Ice Wand or hardcoding weapon names inside `BattleEngine` breaks faction consistency.

### Classes
- **Abstract Factory**: `arena.factory.FactionFactory` (interface)
- **Concrete Factories**:
  - `arena.factory.FireFactory` → creates `Fire Warrior` (`Flame Sword`, 120 HP, 20 ATK) and `Fire Mage` (`Pyre Staff`, 90 HP, 28 ATK).
  - `arena.factory.IceFactory` → creates `Ice Warrior` (`Frost Axe`, 120 HP, 20 ATK) and `Ice Mage` (`Glacier Wand`, 90 HP, 28 ATK).

`BattleEngine.createFactory(Faction)` picks the matching factory once; `buildTeam(...)` only depends on `FactionFactory`.

### Benefit
- Guarantees every fighter on a team receives the right faction, role stats, and weapon.
- `BattleEngine` never calls `new Fighter(...)` or `new Weapon(...)` directly.
- Adding a third faction (e.g., **Lightning**) only requires adding a `LightningFactory` and enum entry — no changes to `buildTeam(...)`.

### What Would Be Harder Without It
Creation logic with nested `if (faction == FIRE)` checks would be scattered wherever teams or fighters are created, making it easy to accidentally mix Fire and Ice objects.

---

## 3. State Pattern

### Problem
A fighter behaves differently depending on its condition:
- **Normal**: can act normally; clears temporary freeze immunity at turn end.
- **Burning**: can act, takes 6 damage at the start of its team's next 2 turns, then returns to Normal.
- **Frozen**: cannot act during its team's next turn, then thaws to Normal with temporary freeze immunity.

Putting this in `Fighter` with `if/else` or `switch` blocks would make every method brittle and hard to extend.

### Classes
- **State Interface**: `arena.state.FighterState`
- **Concrete States**:
  - `arena.state.NormalState`
  - `arena.state.BurningState`
  - `arena.state.FrozenState`
- **Context**: `arena.composite.Fighter` (stores `private FighterState state`)

There is **no `if/else` or `switch` on state types** anywhere outside `arena.state`. Even the Swing UI (`FighterCardPanel`) uses a `Map<String, Color>` lookup instead of branching on state types.

### Benefit
- Each state's behavior and transitions are isolated in one small, easy-to-read class.
- Enforces the "one state at a time" rule automatically: replacing `state` replaces the old effect cleanly.
- Thaw immunity works naturally because `FrozenState.onTurnEnd` transitions to `NormalState` and sets `freezeImmune = true`, while `NormalState.onTurnEnd` and `BurningState.onTurnEnd` clear it on the following turn.

### What Would Be Harder Without It
`Fighter` would accumulate boolean flags (`isBurning`, `isFrozen`, `burnTurns`, `justThawed`) and tangled conditionals in `canAct()`, `onTurnStart()`, `onTurnEnd()`, `applyBurn()`, and `applyFreeze()`, risking impossible combinations like being simultaneously Burning and Frozen.

---

## 4. Decorator Pattern

### Problem
Fighters can equip two optional bonuses dynamically during combat:
- **Sharp Weapon** (+8 ATK)
- **Shield** (-8 DMG received)

These bonuses must **stack in either order**, be limited to **once per fighter**, and **survive both damage and state changes**.

### Classes
- **Component**: `arena.composite.Combatant`
- **Base Decorator**: `arena.decorator.FighterDecorator` (abstract class)
- **Concrete Decorators**:
  - `arena.decorator.SharpWeaponDecorator`
  - `arena.decorator.ShieldDecorator`

When a fighter equips a bonus, `BattleEngine` wraps the existing `Combatant` inside the decorator and stores the new wrapper in the `Team`:
```java
active.replaceMember(actorIndex, new SharpWeaponDecorator(actor));
```

### Benefit
- Avoids class explosion (`SharpenedFighter`, `ShieldedFighter`, `SharpenedShieldedFighter`, ...).
- Stacking works in any order (`Shield(SharpWeapon(Fighter))` or `SharpWeapon(Shield(Fighter))`).
- Bonuses survive state changes and damage because HP and `FighterState` live inside the wrapped `Fighter`, while decorators remain wrapped around it.

### Key Interaction: Decorator + State (`self` Forwarding)
A subtle bug in Decorator implementations happens when a wrapped `Fighter` calls `state.onTurnStart(this)` — passing `this` would bypass any outer `ShieldDecorator`!
Our `Combatant` interface solves this cleanly with `onTurnStart(Combatant self)` / `onTurnEnd(Combatant self)`:
1. Calling `member.onTurnStart()` invokes `this.onTurnStart(this)` on the **outermost** decorator.
2. `FighterDecorator` forwards `self` unchanged down to `Fighter`.
3. `BurningState` calls `self.takeDamage(6)` through the **outermost** decorator, so a `ShieldDecorator` reduces burn damage (`6 - 8 = 0`) cleanly!

### What Would Be Harder Without It
You would either create subclasses for every bonus combination or stuff bonus booleans and math directly into `Fighter`, breaking the Open/Closed Principle whenever a new item or buff is introduced.

---

## Why No Singleton?
Using a Singleton for `BattleEngine` would introduce global mutable state, making it harder to reset matches, run 100 independent simulations in `ArenaTest`, or test multiple games safely. Instead, `ElementalArenaFrame`, `ConsoleGame`, and `ArenaTest` each instantiate their own `BattleEngine`.
