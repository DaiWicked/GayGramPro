package org.telegram.ui.Components;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;

/**
 * Lightweight circular liquid-glass backdrop for native ActionBar back buttons.
 * Uses cached linear gradients only: no blur sampling, RenderEffect or bitmaps.
 */
public final class GlassBackButtonDrawable extends Drawable {

    private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private LinearGradient fillShader;
    private LinearGradient strokeShader;
    private int cachedDiameter = -1;
    private boolean cachedDark;
    private int drawableAlpha = 255;
    private float pressProgress;

    public void setPressProgress(float progress) {
        float p = Math.max(0f, Math.min(1f, progress));
        if (Math.abs(pressProgress - p) > 0.0005f) {
            pressProgress = p;
            invalidateSelf();
        }
    }

    public GlassBackButtonDrawable() {
        strokePaint.setStyle(Paint.Style.STROKE);
    }

    private void ensureShaders(int diameter) {
        final boolean dark = Theme.isCurrentThemeDark();
        if (fillShader != null && cachedDiameter == diameter && cachedDark == dark) {
            return;
        }
        cachedDiameter = diameter;
        cachedDark = dark;
        final int fillTop = dark ? 0x4DFFFFFF : 0xF0FFFFFF;
        final int fillBottom = dark ? 0x26FFFFFF : 0xB8FFFFFF;
        final int strokeTop = dark ? 0x80FFFFFF : 0xFFFFFFFF;
        final int strokeBottom = dark ? 0x24FFFFFF : 0x30000000;
        fillShader = new LinearGradient(0, -diameter / 2f, 0, diameter / 2f,
                new int[]{fillTop, fillBottom}, new float[]{0f, 1f}, Shader.TileMode.CLAMP);
        strokeShader = new LinearGradient(0, -diameter / 2f, 0, diameter / 2f,
                new int[]{strokeTop, strokeBottom}, new float[]{0f, 1f}, Shader.TileMode.CLAMP);
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        final android.graphics.Rect bounds = getBounds();
        if (bounds.isEmpty()) {
            return;
        }
        final float cx = bounds.exactCenterX();
        final float cy = bounds.exactCenterY();
        final float radius = AndroidUtilities.dpf2(22f);
        final int diameter = Math.round(radius * 2f);
        ensureShaders(diameter);

        final boolean dark = Theme.isCurrentThemeDark();
        shadowPaint.setColor(dark ? 0x38000000 : 0x22000000);
        shadowPaint.setAlpha(Math.round(Color.alpha(shadowPaint.getColor()) * (drawableAlpha / 255f)));
        canvas.drawCircle(cx, cy + AndroidUtilities.dpf2(1.2f), radius + AndroidUtilities.dpf2(0.5f), shadowPaint);

        canvas.save();
        canvas.translate(cx, cy);
        fillPaint.setShader(fillShader);
        fillPaint.setAlpha(drawableAlpha);
        canvas.drawCircle(0, 0, radius, fillPaint);
        if (pressProgress > 0.001f) {
            fillPaint.setShader(null);
            fillPaint.setColor(0xFFFFFFFF);
            fillPaint.setAlpha(Math.round(38 * pressProgress) * drawableAlpha / 255);
            canvas.drawCircle(0, 0, radius, fillPaint);
        }

        strokePaint.setShader(strokeShader);
        strokePaint.setStrokeWidth(AndroidUtilities.dpf2(0.65f + 0.55f * pressProgress));
        strokePaint.setAlpha(Math.min(255, Math.round(drawableAlpha * (1f + 0.25f * pressProgress))));
        canvas.drawCircle(0, 0, radius - AndroidUtilities.dpf2(0.33f), strokePaint);
        canvas.restore();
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
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        fillPaint.setColorFilter(colorFilter);
        strokePaint.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}