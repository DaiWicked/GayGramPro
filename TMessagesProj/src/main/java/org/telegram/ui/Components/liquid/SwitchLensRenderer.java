package org.telegram.ui.Components.liquid;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.RuntimeShader;
import android.graphics.Shader;

import androidx.annotation.RequiresApi;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;

/**
 * Hardware lens for the lifted Glasmio switch thumb. The real sampled page backdrop is bound
 * as the shader's content input; the current track is composited procedurally in local canvas
 * pixels, then the AGSL refraction/blur/ring optics run in a single RuntimeShader paint pass.
 */
@RequiresApi(api = 33)
public final class SwitchLensRenderer {
    private final RuntimeShader shader;
    private final Paint lensPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF drawRect = new RectF();
    private final Matrix bitmapMatrix = new Matrix();
    private BitmapShader backdropShader;
    private Bitmap lastBackdrop;

    public SwitchLensRenderer() {
        String code = AndroidUtilities.readRes(R.raw.glass_switch_lens);
        shader = new RuntimeShader(code);
        lensPaint.setShader(shader);
    }

    /**
     * Draws the lens in the same coordinate space as the Switch canvas.
     */
    public void draw(Canvas canvas, float centerX, float centerY, float width, float height,
                     float trackLeft, float trackTop, float trackWidth, float trackHeight,
                     int cardColor, int trackColor, int tintColor, float press, boolean isDark,
                     Bitmap backdrop, float backdropLeft, float backdropTop,
                     float backdropWidth, float backdropHeight) {
        if (width <= 0f || height <= 0f) return;
        if (backdrop == null || backdrop.isRecycled() || backdropWidth <= 0f || backdropHeight <= 0f) {
            return;
        }
        final float p = Math.max(0f, Math.min(1f, press));
        final float density = AndroidUtilities.density;
        final float thickness = AndroidUtilities.dpf2(11f) * (0.72f + 0.55f * p);
        final float ta = 0.24f * p;

        if (backdropShader == null || lastBackdrop != backdrop) {
            lastBackdrop = backdrop;
            backdropShader = new BitmapShader(backdrop, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            shader.setInputShader("content", backdropShader);
        }
        bitmapMatrix.reset();
        bitmapMatrix.setScale(backdropWidth / backdrop.getWidth(), backdropHeight / backdrop.getHeight());
        bitmapMatrix.postTranslate(backdropLeft, backdropTop);
        backdropShader.setLocalMatrix(bitmapMatrix);

        shader.setFloatUniform("center", centerX, centerY);
        shader.setFloatUniform("halfSize", width / 2f, height / 2f);
        shader.setFloatUniform("cornerRadius", height / 2f);
        shader.setFloatUniform("thickness", thickness);
        shader.setFloatUniform("refractIndex", 1.52f);
        shader.setFloatUniform("refractIntensity", 0.72f * (0.45f + 0.75f * p));
        shader.setFloatUniform("magnification", 1.04f + 0.12f * p);
        shader.setFloatUniform("lensDensity", density);
        shader.setFloatUniform("lift", p);
        shader.setFloatUniform("materialOpacity", p);
        shader.setFloatUniform("ringOpacity", (isDark ? 0.4f : 0.15f) * p);
        shader.setFloatUniform("shadowOpacity", 0.0018f * p);
        shader.setFloatUniform("belowAmount", (50f + (9f - 50f) * p) * density);
        shader.setFloatUniform("tintColor", Color.red(tintColor) / 255f * ta,
                Color.green(tintColor) / 255f * ta, Color.blue(tintColor) / 255f * ta, ta);
        shader.setFloatUniform("highlightAlpha", 0.34f + 0.30f * p);
        shader.setFloatUniform("trackCenter", trackLeft + trackWidth / 2f, trackTop + trackHeight / 2f);
        shader.setFloatUniform("trackHalf", trackWidth / 2f, trackHeight / 2f);
        shader.setFloatUniform("trackRadius", trackHeight / 2f);
        shader.setFloatUniform("trackColor", Color.red(trackColor) / 255f,
                Color.green(trackColor) / 255f, Color.blue(trackColor) / 255f, Color.alpha(trackColor) / 255f);

        final float margin = AndroidUtilities.dpf2(28f);
        drawRect.set(centerX - width / 2f - margin, centerY - height / 2f - margin,
                centerX + width / 2f + margin, centerY + height / 2f + margin);
        canvas.drawRect(drawRect, lensPaint);
    }
}