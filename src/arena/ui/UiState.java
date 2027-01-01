package arena.ui;

/**
 * Shared UI screen and input-phase enums used across the split {@code arena.ui} classes.
 */
final class UiState {
    enum ScreenMode {
        START, BATTLE, GAME_OVER
    }

    enum InputPhase {
        CHOOSE_HERO, CHOOSE_POWER, CHOOSE_TARGET, ANIMATING, ENEMY_TURN
    }

    private UiState() {
    }
}
