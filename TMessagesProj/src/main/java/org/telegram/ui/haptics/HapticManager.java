package org.telegram.ui.haptics;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.view.HapticFeedbackConstants;
import android.view.View;

import org.telegram.messenger.ApplicationLoader;

/**
 * Intent-based haptic layer for the View/Java UI.
 *
 * Uses the platform Vibrator directly so feedback works even when a RecyclerView item or
 * switch row does not accept performHapticFeedback(). Falls back to View haptics when
 * no vibrator service is available.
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
     * Plays the haptic mapped to {@code intent}.
     * Safe to call from touch handlers; no-op when haptics are off or throttled.
     */
    public static void perform(View view, HapticIntent intent) {
        if (intent == null) {
            return;
        }
        Context context = view != null ? view.getContext() : ApplicationLoader.applicationContext;
        if (context == null) {
            return;
        }
        if (!isEnabled(context)) {
            return;
        }
        long now = SystemClock.uptimeMillis();
        long cooldown = intent == HapticIntent.EDGE ? EDGE_COOLDOWN_MS : DEFAULT_THROTTLE_MS;
        // TOGGLE_ON / TOGGLE_OFF alternate on rapid taps; share one throttle slot so they cannot double-fire.
        int throttleIndex = intent == HapticIntent.TOGGLE_OFF ? HapticIntent.TOGGLE_ON.ordinal() : intent.ordinal();
        synchronized (LOCK) {
            if (now - LAST_TRIGGER[throttleIndex] < cooldown) {
                return;
            }
            LAST_TRIGGER[throttleIndex] = now;
        }
        // Prefer the platform's semantic haptic first; only fall back to a raw vibrator when the view rejects it.
        int constant = constantFor(intent);
        if (view != null && constant >= 0 && view.performHapticFeedback(constant)) {
            return;
        }
        vibrate(context, intent);
    }

    /** Direct platform vibration; returns true if the vibrator accepted the request. */
    private static boolean vibrate(Context context, HapticIntent intent) {
        try {
            Vibrator vibrator;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                VibratorManager manager = (VibratorManager) context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                vibrator = manager != null ? manager.getDefaultVibrator() : null;
            } else {
                vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
            }
            if (vibrator == null || !vibrator.hasVibrator()) {
                return false;
            }
            long durationMs;
            int amplitude;
            switch (intent) {
                case EDGE:
                    durationMs = 28L;
                    amplitude = 150;
                    break;
                case TOGGLE_ON:
                case TOGGLE_OFF:
                case CONFIRM:
                case REJECT:
                case THRESHOLD:
                    durationMs = 20L;
                    amplitude = 120;
                    break;
                case LONG_PRESS:
                    durationMs = 35L;
                    amplitude = 160;
                    break;
                case PRESS:
                case HANDLE_MOVE:
                    durationMs = 14L;
                    amplitude = 90;
                    break;
                case TICK:
                default:
                    durationMs = 10L;
                    amplitude = 70;
                    break;
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (vibrator.hasAmplitudeControl()) {
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude));
                } else {
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE));
                }
            } else {
                vibrator.vibrate(durationMs);
            }
            return true;
        } catch (Throwable ignore) {
            return false;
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