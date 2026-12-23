package org.telegram.ui.Components;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Static Windows 11 OOBE-inspired ambient gradient for the settings profile header.
 * Uses only platform shaders and cached gradients; no bitmaps or per-frame effects.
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

    private final Paint basePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint spotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fadePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Rect bounds = new Rect();
    private final float[] spotCenters = new float[6];
    private final float[] spotRadii = new float[3];
    private final RadialGradient[] spotShaders = new RadialGradient[3];

    private LinearGradient baseGradient;
    private LinearGradient fadeGradient;
    private int fadeColor = Color.BLACK;
    private boolean dark;
    private int drawableAlpha = 255;
    private boolean colorsDirty = true;

    public void updateColors(boolean isDark, int bottomFadeColor) {
        dark = isDark;
        fadeColor = bottomFadeColor;
        colorsDirty = true;
        rebuildShaders();
        invalidateSelf();
    }

    @Override
    protected void onBoundsChange(@NonNull Rect r) {
        super.onBoundsChange(r);
        bounds.set(r);
        rebuildShaders();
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
        final float width = right - left;
        final float height = bottom - top;

        final int baseTop = dark ? DARK_BASE_TOP : LIGHT_BASE_TOP;
        final int baseBottom = dark ? DARK_BASE_BOTTOM : LIGHT_BASE_BOTTOM;
        baseGradient = new LinearGradient(left, top, left, bottom,
                new int[]{baseTop, baseBottom}, new float[]{0f, 1f}, Shader.TileMode.CLAMP);

        spotCenters[0] = left + width * 0.10f;
        spotCenters[1] = top + height * 0.12f;
        spotCenters[2] = left + width * 0.92f;
        spotCenters[3] = top + height * 0.18f;
        spotCenters[4] = left + width * 0.62f;
        spotCenters[5] = top + height * 0.86f;

        spotRadii[0] = width * 0.78f;
        spotRadii[1] = width * 0.72f;
        spotRadii[2] = width * 0.66f;

        final int blue = dark ? DARK_BLUE_SPOT : LIGHT_BLUE_SPOT;
        final int purple = dark ? DARK_PURPLE_SPOT : LIGHT_PURPLE_SPOT;
        final int cyan = dark ? DARK_CYAN_SPOT : LIGHT_CYAN_SPOT;
        spotShaders[0] = createSpot(0, blue);
        spotShaders[1] = createSpot(1, purple);
        spotShaders[2] = createSpot(2, cyan);

        final float fadeStart = top + height * 0.60f;
        fadeGradient = new LinearGradient(left, fadeStart, left, bottom,
                new int[]{Color.TRANSPARENT, fadeColor}, new float[]{0f, 1f}, Shader.TileMode.CLAMP);
    }

    private RadialGradient createSpot(int index, int color) {
        final int centerX = Math.round(spotCenters[index * 2]);
        final int centerY = Math.round(spotCenters[index * 2 + 1]);
        final float radius = Math.max(1f, spotRadii[index]);
        return new RadialGradient(centerX, centerY, radius,
                new int[]{color, color & 0x00FFFFFF},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP);
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        if (bounds.isEmpty()) {
            return;
        }
        if (colorsDirty) {
            rebuildShaders();
        }
        basePaint.setShader(baseGradient);
        basePaint.setAlpha(drawableAlpha);
        canvas.drawRect(bounds, basePaint);

        spotPaint.setAlpha(drawableAlpha);
        for (int i = 0; i < spotShaders.length; i++) {
            spotPaint.setShader(spotShaders[i]);
            canvas.drawCircle(spotCenters[i * 2], spotCenters[i * 2 + 1], spotRadii[i], spotPaint);
        }

        fadePaint.setShader(fadeGradient);
        fadePaint.setAlpha(drawableAlpha);
        canvas.drawRect(bounds.left, bounds.top + bounds.height() * 0.60f, bounds.right, bounds.bottom, fadePaint);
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