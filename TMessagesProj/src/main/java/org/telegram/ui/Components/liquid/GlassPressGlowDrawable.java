package org.telegram.ui.Components.liquid;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Backdrop-independent press light matching the position and lifetime of Glasmio's press glow. */
public class GlassPressGlowDrawable extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clipPath = new Path();
    private float progress;
    private float dissipation;
    private float touchX;
    private float touchY;
    private boolean dark;

    public void setState(float progress, float dissipation, float touchX, float touchY, boolean dark) {
        this.progress = progress;
        this.dissipation = dissipation;
        this.touchX = touchX;
        this.touchY = touchY;
        this.dark = dark;
        invalidateSelf();
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        if (progress <= 0.001f) return;
        float w = getBounds().width();
        float h = getBounds().height();
        if (w <= 0 || h <= 0) return;
        float cx = touchX;
        float cy = touchY;
        float radius = Math.min(w, h) * 0.78f * (1f + 3f * Math.max(0f, Math.min(1f, dissipation)));
        float baseAlpha = (dark ? 0.30f : 0.42f) * Math.max(0f, Math.min(1f, progress));
        int inner = Color.argb((int) (255 * baseAlpha), 255, 255, 255);
        int mid = Color.argb((int) (255 * baseAlpha * 0.45f), 255, 255, 255);
        int outer = Color.argb(0, 255, 255, 255);
        paint.setShader(new RadialGradient(cx, cy, radius,
                new int[]{inner, mid, outer}, new float[]{0f, 0.42f, 1f}, Shader.TileMode.CLAMP));
        clipPath.reset();
        clipPath.addCircle(w / 2f, h / 2f, Math.min(w, h) * 0.42f, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clipPath);
        canvas.drawCircle(cx, cy, radius, paint);
        canvas.restore();
    }

    @Override
    public void setAlpha(int alpha) {
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}