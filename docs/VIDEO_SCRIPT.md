# Elemental Arena — Video Presentation Script (5–6 Minutes)

Total target time: **5 min 40 s**. Record with **both human voices** (Issam and Dhia) speaking naturally in your own words — **do not use AI narration or silent recordings**.

Upload the final video to **Google Drive** and set sharing to **"Anyone with the link — Viewer"**.

---

## 0:00 – 0:40 | Introduction & Architecture (40 s — Issam)
- Introduce **Elemental Arena**: pure Java 17+, zero external libraries, Swing/Java2D GUI + Console mode, **no Singleton**.
- Name the team and class (ING-INF, Design Patterns 2026–2027).
- Briefly state the design goal: keep rules strictly out of `arena.ui` so the game stays testable, modular, and easy to extend.
- Show the package diagram from `README.md` or `docs/ARCHITECTURE.md` on screen (`model`, `composite`, `factory`, `state`, `decorator`, `strategy`, `game`, `ui`).

## 0:40 – 1:40 | Live Demo (60 s — Dhia)
- Launch `java -cp out arena.ui.ElementalArenaFrame`.
- Point out the clean **Start screen** (no HP bars bleeding through the text) and pick **Hard** difficulty + **Fire**.
- Note that the **starting team is chosen randomly** (show the opening banner: `"You move first!"` or `"Enemy moves first!"`).
- Equip **Sharp Weapon (+8 ATK)** and then **Shield (−8 DMG)** on the same Warrior — show both `EQUIPPED` stamps and the shield dome + sword sparkle.
- Perform a **Single Attack** to inflict **Burning** (`14 DMG × 2 turns`, flame overlay + flame icon).
- Use **Storm (Team Attack)** to hit both living enemies at once and show the **2-turn recharge counter**.
- Mention `ConsoleGame` (also supports Easy/Hard and exits cleanly on `Ctrl+D`).

## 1:40 – 2:20 | Pattern 1: Composite (40 s — Issam)
- **Show**: `Combatant.java`, `Hero.java`, `Team.java`, and `BattleEngine.performTeamAttack`.
- **Key points**:
  - Previously `Combatant` was too wide — `Team` had to return `null` for role/weapon/state.
  - Now `Combatant` holds only shared operations (name, faction, HP, alive, canAct, takeDamage, turn hooks); `Hero extends Combatant` holds fighter-only details.
  - Zero `instanceof`, zero dummy methods. Storm just calls `enemyComposite.takeDamage(halfDamage)`.

## 2:20 – 3:00 | Pattern 2: Abstract Factory (40 s — Dhia)
- **Show**: `FactionFactory.java`, `FireFactory.java`, `IceFactory.java`, `FactionRegistry.java`, `ThemeColors.java`.
- **Key points**:
  - Each factory builds a complete matching family: Warrior, Mage, weapons, `ElementalEffect`, and pure RGB `FactionTheme`.
  - `FactionRegistry` replaces the old fallback to `IceFactory` and throws on unknown factions.
  - `arena.ui` looks up theme colors and painters via `theme.key()` — zero `== Faction.FIRE` conditionals and zero AWT imports outside `ui`.

## 3:00 – 3:40 | Pattern 3: State (40 s — Issam)
- **Show**: `FighterState.java`, `NormalState.java`, `BurningState.java`, `FrozenState.java`.
- **Key points**:
  - One active state per fighter; transitions replace the object cleanly.
  - **Burning** ticks `14` damage at the start of the next 2 turns; **Frozen** skips a turn and grants temporary thaw immunity on turn end.
  - Zero `if/else` or `switch` on state types outside `arena.state` (`HeroRenderer` uses map lookups).

## 3:40 – 4:20 | Pattern 4: Decorator (40 s — Dhia)
- **Show**: `FighterDecorator.java`, `SharpWeaponDecorator.java`, `ShieldDecorator.java`.
- **Key points**:
  - Bonuses wrap the `Hero` in either order via `team.replaceMember(...)`, once per fighter, surviving damage and state changes.
  - **Technical highlight**: `onTurnStart()` passes `this` (the **outermost** decorator) as `self`, so `BurningState` calls `self.takeDamage(14)` through `ShieldDecorator` — reducing burn from `14` to `6` instead of bypassing the Shield!

## 4:20 – 5:00 | Pattern 5: Strategy (40 s — Issam)
- **Show**: `AIStrategy.java`, `RandomStrategy.java`, `TacticalStrategy.java`, `ComputerAI.java`.
- **Key points**:
  - `Easy` (`RandomStrategy`) preserves the original behavior; `Hard` (`TacticalStrategy`) takes lethal Storms and highest-threat KOs, avoids useless Freezes (via `ElementalEffect.isUsefulOn`), and equips bonuses when healthy.
  - Both accept an injectable `Random` for repeatable tests. Difficulty switches cleanly in both GUI and Console mode.

## 5:00 – 5:40 | Tests, Balance & Conclusion (40 s — Dhia)
- **Show**: `java -cp out ArenaTest` output (**200 passed, 0 failed**).
- **Explain the balance fix**:
  - Before: Ice won **78.37%** moving first and **51.50%** second (combined **64.93%**) because Shield cancelled 6 burn damage down to 0 and the player always moved first.
  - After: **Random starting team** + **14 burn damage** (Shield reduces 14 → 6). Over 10,000 seeded matches per starting order, combined win rate is **50.99% Fire / 49.01% Ice** with average length **12.10 turns**.
- **Close**: Note how splitting `ArenaCanvas` into focused helpers (`ArenaAnimator`, `ArenaHud`, `ArenaOverlays`, `ArenaInputController`) completed the separation of responsibilities. Thank the professor!
