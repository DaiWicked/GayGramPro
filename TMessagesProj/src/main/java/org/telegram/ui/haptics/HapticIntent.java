package org.telegram.ui.haptics;

/**
 * Semantic haptic intents. Call sites describe *what happened*, not which vibration to play,
 * so every surface in the app shares the same small haptic vocabulary.
 */
public enum HapticIntent {
    /** Light confirmation: folder chip, segmented control, small selection. */
    TICK,
    /** A dragged list hit its top or bottom edge and the finger keeps pulling. */
    EDGE,
    /** A switch changed to on. */
    TOGGLE_ON,
    /** A switch changed to off. */
    TOGGLE_OFF,
    /** Press-down acknowledgement. */
    PRESS,
    /** Long-press gesture recognized. */
    LONG_PRESS,
    /** A drag/swipe crossed its activation threshold. */
    THRESHOLD,
    /** Action succeeded. */
    CONFIRM,
    /** Action rejected or failed. */
    REJECT,
    /** Drag handle moved across a detent. */
    HANDLE_MOVE,
    /** Inertial scroll came to rest (reserved, muted by default). */
    SCROLL_END
}