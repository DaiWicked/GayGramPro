package org.telegram.ui.haptics;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.View;

import org.telegram.messenger.ApplicationLoader;

/**
 * Intent-based haptic layer for the View/Java UI.
 *
 * Design:
 * - Two modes: follow system (default, on) and off. We only call View.performHapticFeedback(),
 *   which already respects the system haptic-feedback master switch and needs no permission.
 * - One shared feel per intent across the app.
 * - Global throttling per intent (70 ms) and a 400 ms cooldown for EDGE so holding a finger
 *   against the list edge produces a single crisp "click", not a buzzing stream.
 */
public final class HapticManager {

    private static final String PREFS_NAME = "gaygram_haptics";
    private static final String KEY_ENABLED = "enabled";

    private static final long DEFAULT_THROTTLE_MS = 70L;
    private static final long EDGE_COOLDOWN_MS = 400L;

    private static final Object LOCK = new Object();
    private static final long[] LAST_TRIGGER = new long[HapticIntent.values().length];

    private HapticManager() {
    }

    public static boolean isEnabled() {
        Context context = ApplicationLoader.applicationContext;
        return context == null || isEnabled(context);
    }

    public static boolean isEnabled(Context context) {
        if (context == null) {
            return true;
        }
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(KEY_ENABLED, true);
    }

    public static void setEnabled(boolean enabled) {
        setEnabled(ApplicationLoader.applicationContext, enabled);
    }

    public static void setEnabled(Context context, boolean enabled) {
        if (context == null) {
            return;
        }
        context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_ENABLED, enabled).apply();
        if (enabled) {
            resetThrottle();
        }
    }

    public static void resetThrottle() {
        synchronized (LOCK) {
            for (int i = 0; i < LAST_TRIGGER.length; i++) {
                LAST_TRIGGER[i] = 0L;
            }
        }
    }

    /**
     * Plays the haptic mapped to {@code intent} on {@code view}.
     * Safe to call from touch handlers; no-op when haptics are off or throttled.
     */
    public static void perform(View view, HapticIntent intent) {
        if (view == null || intent == null) {
            return;
        }
        Context context = view.getContext();
        if (context != null && !isEnabled(context)) {
            return;
        }
        long now = SystemClock.uptimeMillis();
        long cooldown = intent == HapticIntent.EDGE ? EDGE_COOLDOWN_MS : DEFAULT_THROTTLE_MS;
        synchronized (LOCK) {
            int index = intent.ordinal();
            if (now - LAST_TRIGGER[index] < cooldown) {
                return;
            }
            LAST_TRIGGER[index] = now;
        }
        int constant = constantFor(intent);
        if (constant >= 0) {
            view.performHapticFeedback(constant);
        }
    }

    /** Maps a semantic intent to a platform HapticFeedbackConstants value, with API fallbacks. */
    public static int constantFor(HapticIntent intent) {
        switch (intent) {
            case TICK:
                return Build.VERSION.SDK_INT >= 34 ? HapticFeedbackConstants.SEGMENT_TICK : HapticFeedbackConstants.CLOCK_TICK;
            case EDGE:
                return Build.VERSION.SDK_INT >= 34 ? HapticFeedbackConstants.GESTURE_END : HapticFeedbackConstants.CLOCK_TICK;
            case TOGGLE_ON:
                return Build.VERSION.SDK_INT >= 34 ? HapticFeedbackConstants.TOGGLE_ON : HapticFeedbackConstants.CLOCK_TICK;
            case TOGGLE_OFF:
                return Build.VERSION.SDK_INT >= 34 ? HapticFeedbackConstants.TOGGLE_OFF : HapticFeedbackConstants.CLOCK_TICK;
            case PRESS:
                return HapticFeedbackConstants.CONTEXT_CLICK;
            case LONG_PRESS:
                return HapticFeedbackConstants.LONG_PRESS;
            case THRESHOLD:
                return Build.VERSION.SDK_INT >= 34 ? HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE : HapticFeedbackConstants.LONG_PRESS;
            case CONFIRM:
                return Build.VERSION.SDK_INT >= 30 ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.LONG_PRESS;
            case REJECT:
                return Build.VERSION.SDK_INT >= 30 ? HapticFeedbackConstants.REJECT : HapticFeedbackConstants.LONG_PRESS;
            case HANDLE_MOVE:
                return Build.VERSION.SDK_INT >= 34 ? HapticFeedbackConstants.TEXT_HANDLE_MOVE : HapticFeedbackConstants.CLOCK_TICK;
            case SCROLL_END:
                return -1;
            default:
                return HapticFeedbackConstants.CLOCK_TICK;
        }
    }
}