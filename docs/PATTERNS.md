# The design patterns in Elemental Arena

We use five patterns: Composite, Abstract Factory, State, Decorator and Strategy. For each one, here is the problem we had, how we solved it, and what it costs us. The game rules are all outside `arena.ui`.

## 1. Composite

**Problem.** Storm hits a whole team, but damage, HP and start or end of turn also apply to a single hero. Our first idea was one big interface for both, but then `Team` had to return `null` for things like its weapon or state.

**Solution.** `Combatant` only has what makes sense for both. `Hero` extends it with what belongs to one character (role, weapon, state, bonuses). `Team` implements `Combatant` and holds the heroes.

```java
Combatant enemyComposite = enemy;
int totalActualDamage = enemyComposite.takeDamage(halfDamage);
```

**What we gain.** The engine deals Storm damage with one call, and `Team` has no fake methods.

**Limit.** There is only one level: a team holds heroes, not other teams. The screen code also assumes two heroes per side.

## 2. Abstract Factory

**Problem.** A faction is a set of things that must match: warrior, mage, weapons, elemental effect and colours. With `if (faction == FIRE)` in many places, it is easy to mix them.

**Solution.** `FireFactory` and `IceFactory` each build their whole family, and `FactionRegistry` gives the right one. The engine only sees `FactionFactory`.

```java
FactionFactory playerFactory = createFactory(playerFaction);
FactionFactory computerFactory = createFactory(computerFaction);
```

**What we gain.** A Fire mage cannot end up with an Ice weapon. Colours are stored as plain numbers, so the factories do not depend on Swing.

**Limit.** A third faction needs more than a new factory: we would also change the `Faction` enum, the registry, the start menu, its click handling and the console menu.

## 3. State

**Problem.** A hero is normal, burning or frozen, and only one at a time. Separate flags like `isBurning` and `isFrozen` could both be true by mistake.

**Solution.** Each state is a class implementing `FighterState`. It says whether the hero can act, what happens at the start and end of a turn, and when to change state.

```java
if (remainingTurns <= 0) {
    self.setState(new NormalState());
    return message + ". The burn fades.";
}
```

**What we gain.** Burn and freeze rules are each in their own place. A new state starts as a new class, although something must also apply it.

**Limit.** "Defeated" is not a state class, just a check on HP. To follow all the transitions you have to read three files.

## 4. Decorator

**Problem.** A hero can take a sword (+8 attack) and a shield (-8 damage), in any order, during the match. A subclass for every combination would grow quickly.

**Solution.** `SharpWeaponDecorator` and `ShieldDecorator` wrap the hero. The wrapper replaces the hero in its team, so HP and state stay the same.

```java
public List<String> onTurnStart() {
    return onTurnStart(this);
}
```

Passing `this` matters: the burn damage then goes through the shield too, so 14 becomes 6.

**What we gain.** Each bonus has its own small class, and the order does not matter.

**Limit.** `Hero` has `hasSharpWeapon()` and `hasShield()`, so it knows about our two bonuses. A third one would mean changes in several files.

## 5. Strategy

**Problem.** We wanted an easy and a hard computer player without filling one class with `if` statements.

**Solution.** `RandomStrategy` and `TacticalStrategy` implement `AIStrategy`. `ComputerAI` uses whichever was chosen. Strategies read the match through `BattleView`.

```java
public GameAction chooseAction(BattleView view) {
    return strategy.chooseAction(view);
}
```

**What we gain.** A new difficulty is a new class plus a menu option. We can pass a seeded `Random` to repeat a match in tests.

**Limit.** The hard strategy follows fixed priorities and can be predictable.

## Why no Singleton?

The tests run thousands of matches. With one shared engine, each match could leave data behind for the next, so each caller creates its own.

## About balance

We changed burn damage from 6 to 14 and pick the first team at random. With random moves, over 10,000 matches for each starting order, Fire wins 50.99% and Ice 49.01%. The team that starts still wins about 63 to 65%. When the hard strategy plays both sides, the starting team won every match.
