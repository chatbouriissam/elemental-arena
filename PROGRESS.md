# Progress — Elemental Arena

## Current Status
Branch `improvements` implements all required refactors, the fifth pattern (**Strategy**), balance tuning, real screenshots, and updated documentation. Ready for review and pull request into `master` (default branch on GitHub).

## Summary of Improvements
- **Bug fixes**: Hidden fighters/HP bars on Start screen; clean EOF (`Ctrl+D`) exit in `ConsoleGame`; single source of truth for `isActionAllowed` and `getLegalActions` in `BattleEngine`.
- **Composite**: Split `Combatant` (shared team/hero interface) and `Hero extends Combatant` (individual fighter/decorator contract). Removed all dummy methods and `null` returns from `Team`.
- **Abstract Factory**: Added `FactionRegistry`, `ElementalEffect`, and framework-independent `FactionTheme`; removed silent `IceFactory` fallback and all `== Faction.FIRE` conditionals from `arena.ui`.
- **Separation of responsibilities**: Split `ArenaCanvas` into `UiState`, `ArenaAnimator`, `ArenaHud`, `ArenaOverlays`, `ArenaInputController`, and `ThemeColors`; fixed silhouette hit-flash rendering and banner text during animations.
- **Strategy (5th pattern)**: Added `arena.strategy.{AIStrategy, RandomStrategy, TacticalStrategy}` with injectable `Random` and difficulty selection in both GUI and Console mode.
- **Balance**: Randomized starting team (injectable `Random`) and raised `BurningState.BURN_DAMAGE` from `6` to `14` (Shield reduces burn `14 → 6` through the outer decorator chain). Combined 20,000-match balance: **50.99% Fire / 49.01% Ice**, avg **12.10 turns**.
- **Screenshots & Docs**: Captured 8 real 1280×720 screenshots in `docs/screenshots/` via `tools/CaptureScreenshots.java`; rewrote `README.md`, `docs/PATTERNS.md`, `docs/UML.md`, `docs/VIDEO_SCRIPT.md`, and added `docs/ARCHITECTURE.md`.
- **Tests**: `ArenaTest` passes **200/200** checks including Composite, Abstract Factory, Strategy, legal-action parity, random start order, 20,000-match balance, and UI bounds/flow checks.

## Remaining Human Tasks
- Fill in `Dhia [surname]` and `ING-INF [A/B/C/D]` in `README.md`.
- Record the 5–6 minute team presentation video with human voices using `docs/VIDEO_SCRIPT.md`.
- Upload video to Google Drive, set sharing to **"Anyone with the link — Viewer"**, and add the link in `README.md`.
- Review and merge the pull request from `improvements` into `master`.
