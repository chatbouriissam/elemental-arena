package arena.ui;

/**
 * Shared UI screen and input-phase enums used across the split {@code arena.ui} classes.
 */
final class UiState {
    enum ScreenMode {
        START, BATTLE, GAME_OVER
    }

    enum InputPhase {
        INTRO,
        CHOOSE_HERO,
        CHOOSE_POWER,
        CHOOSE_TARGET,
        ENEMY_BANNER,
        ENEMY_ACTOR,
        ENEMY_TELEGRAPH,
        ANIMATING,
        POST_ACTION_HOLD
    }

    private UiState() {
    }
}
