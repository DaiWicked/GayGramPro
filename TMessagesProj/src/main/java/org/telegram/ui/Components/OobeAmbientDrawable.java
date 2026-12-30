package org.telegram.ui.Components;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.animation.LinearInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Windows 11 OOBE-inspired ambient gradient for the settings profile header.
 * Uses platform shaders only; the three coloured spots slowly drift and breathe while the
 * header is visible and resumed, and fall back to the original static layout when paused,
 * disabled or when system animations are turned off.
 */
public final class OobeAmbientDrawable extends Drawable {

    private static final int DARK_BASE_TOP = 0xFF0F1A2E;
    private static final int DARK_BASE_BOTTOM = 0xFF141926;
    private static final int DARK_BLUE_SPOT = 0x4D2563EB;
    private static final int DARK_PURPLE_SPOT = 0x407C3AED;
    private static final int DARK_CYAN_SPOT = 0x3306B6D4;

    private static final int LIGHT_BASE_TOP = 0xFFE4F0FF;
    private static final int LIGHT_BASE_BOTTOM = 0xFFEEF3FA;
    private static final int LIGHT_BLUE_SPOT = 0x5960A5FA;
    private static final int LIGHT_PURPLE_SPOT = 0x47A78BFA;
    private static final int LIGHT_CYAN_SPOT = 0x4022D3EE;

    private static final long ANIMATION_CYCLE_MS = 20000L;
    private static final float TWO_PI = (float) (Math.PI * 2.0);

    private final Paint basePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint spotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fadePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Rect bounds = new Rect();
    private final RadialGradient[] spotShaders = new RadialGradient[3];
    private final Matrix spotMatrix = new Matrix();

    private LinearGradient baseGradient;
    private LinearGradient fadeGradient;
    private int fadeColor = Color.BLACK;
    private boolean dark;
    private int drawableAlpha = 255;
    private boolean colorsDirty = true;

    private boolean animated = true;
    private boolean paused;
    private boolean visible;
    private float phase;
    private ValueAnimator animator;

    private final ValueAnimator.AnimatorUpdateListener animatorListener = animation -> {
        phase = (float) animation.getAnimatedValue();
        invalidateSelf();
    };

    public void updateColors(boolean isDark, int bottomFadeColor) {
        dark = isDark;
        fadeColor = bottomFadeColor;
        colorsDirty = true;
        rebuildShaders();
        invalidateSelf();
    }

    /** Permanently enables or disables the ambient drift (disabled for full-page backdrop captures). */
    public void setAnimated(boolean animated) {
        if (this.animated != animated) {
            this.animated = animated;
            if (!animated) {
                stopAnimator();
            }
            updateAnimator();
        }
    }

    /** Temporarily pauses the drift while the owning screen is not resumed. */
    public void setPaused(boolean paused) {
        if (this.paused != paused) {
            this.paused = paused;
            updateAnimator();
        }
    }

    @Override
    protected void onBoundsChange(@NonNull Rect r) {
        super.onBoundsChange(r);
        bounds.set(r);
        rebuildShaders();
        updateAnimator();
    }

    @Override
    public boolean setVisible(boolean visible, boolean restart) {
        final boolean changed = super.setVisible(visible, restart);
        this.visible = visible;
        if (!visible) {
            stopAnimator();
        } else {
            updateAnimator();
        }
        return changed;
    }

    private void updateAnimator() {
        final boolean systemAnimations = Build.VERSION.SDK_INT < Build.VERSION_CODES.O
                || ValueAnimator.areAnimatorsEnabled();
        final boolean shouldRun = animated && !paused && visible && !bounds.isEmpty() && systemAnimations;
        if (shouldRun) {
            if (animator == null) {
                startAnimator();
            }
        } else {
            stopAnimator();
        }
    }

    private void startAnimator() {
        final ValueAnimator valueAnimator = ValueAnimator.ofFloat(0f, 1f);
        valueAnimator.setDuration(ANIMATION_CYCLE_MS);
        valueAnimator.setRepeatCount(ValueAnimator.INFINITE);
        valueAnimator.setInterpolator(new LinearInterpolator());
        valueAnimator.addUpdateListener(animatorListener);
        animator = valueAnimator;
        valueAnimator.start();
        if (phase > 0f) {
            valueAnimator.setCurrentPlayTime((long) (phase * ANIMATION_CYCLE_MS));
        }
    }

    private void stopAnimator() {
        if (animator != null) {
            animator.cancel();
            animator.removeUpdateListener(animatorListener);
            animator = null;
        }
    }

    private void rebuildShaders() {
        if (bounds.isEmpty()) {
            return;
        }
        colorsDirty = false;
        final float left = bounds.left;
        final float top = bounds.top;
        final float right = bounds.right;
        final float bottom = bounds.bottom;
        final float height = bottom - top;

        final int baseTop = dark ? DARK_BASE_TOP : LIGHT_BASE_TOP;
        final int baseBottom = dark ? DARK_BASE_BOTTOM : LIGHT_BASE_BOTTOM;
        baseGradient = new LinearGradient(left, top, left, bottom,
                new int[]{baseTop, baseBottom}, new float[]{0f, 1f}, Shader.TileMode.CLAMP);

        final int blue = dark ? DARK_BLUE_SPOT : LIGHT_BLUE_SPOT;
        final int purple = dark ? DARK_PURPLE_SPOT : LIGHT_PURPLE_SPOT;
        final int cyan = dark ? DARK_CYAN_SPOT : LIGHT_CYAN_SPOT;
        spotShaders[0] = createSpot(blue);
        spotShaders[1] = createSpot(purple);
        spotShaders[2] = createSpot(cyan);

        final float fadeStart = top + height * 0.60f;
        fadeGradient = new LinearGradient(left, fadeStart, left, bottom,
                new int[]{Color.TRANSPARENT, fadeColor}, new float[]{0f, 1f}, Shader.TileMode.CLAMP);
    }

    private RadialGradient createSpot(int color) {
        return new RadialGradient(0f, 0f, 1f,
                new int[]{color, color & 0x00FFFFFF},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP);
    }

    /** Sine wave in [-1, 1] whose value is exactly zero at phase 0 so the static layout is unchanged. */
    private static float wave(float theta, int harmonic, float offset) {
        return 0.5f * (float) (Math.sin(harmonic * theta + offset) - Math.sin(offset));
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        if (bounds.isEmpty()) {
            return;
        }
        if (colorsDirty) {
            rebuildShaders();
        }
        if (animated && !paused && !visible && isVisible()) {
            visible = true;
            updateAnimator();
        }
        final float left = bounds.left;
        final float top = bounds.top;
        final float width = bounds.width();
        final float height = bounds.height();

        basePaint.setShader(baseGradient);
        basePaint.setAlpha(drawableAlpha);
        canvas.drawRect(bounds, basePaint);

        final float theta = phase * TWO_PI;
        spotPaint.setAlpha(drawableAlpha);
        drawSpot(canvas, 0,
                left + width * (0.10f + 0.07f * wave(theta, 1, 0f)),
                top + height * (0.12f + 0.035f * wave(theta, 2, 0.6f)),
                width * 0.78f * (1f + 0.055f * wave(theta, 1, 0.4f)));
        drawSpot(canvas, 1,
                left + width * (0.92f + 0.055f * wave(theta, 1, 1.4f)),
                top + height * (0.18f + 0.03f * wave(theta, 2, 2.2f)),
                width * 0.72f * (1f + 0.055f * wave(theta, 1, 2.0f)));
        drawSpot(canvas, 2,
                left + width * (0.62f + 0.08f * wave(theta, 1, 2.8f)),
                top + height * (0.86f + 0.025f * wave(theta, 2, 4.1f)),
                width * 0.66f * (1f + 0.06f * wave(theta, 1, 4.6f)));

        fadePaint.setShader(fadeGradient);
        fadePaint.setAlpha(drawableAlpha);
        canvas.drawRect(bounds.left, bounds.top + height * 0.60f, bounds.right, bounds.bottom, fadePaint);
    }

    private void drawSpot(Canvas canvas, int index, float centerX, float centerY, float radius) {
        spotMatrix.reset();
        spotMatrix.setScale(radius, radius);
        spotMatrix.postTranslate(centerX, centerY);
        final RadialGradient shader = spotShaders[index];
        shader.setLocalMatrix(spotMatrix);
        spotPaint.setShader(shader);
        canvas.drawCircle(centerX, centerY, radius, spotPaint);
    }

    @Override
    public void setAlpha(int alpha) {
        if (drawableAlpha != alpha) {
            drawableAlpha = alpha;
            invalidateSelf();
        }
    }

    @Override
    public int getAlpha() {
        return drawableAlpha;
    }

    @Override
    public void setColorFilter(@Nullable android.graphics.ColorFilter colorFilter) {
        basePaint.setColorFilter(colorFilter);
        spotPaint.setColorFilter(colorFilter);
        fadePaint.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
