package org.telegram.ui.Components.liquid;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.RuntimeShader;
import android.os.Build;

import androidx.annotation.RequiresApi;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;

/**
 * Hardware lens for the lifted Glasmio switch thumb. It renders the actual card + track scene
 * underneath into a RenderNode, then runs an AGSL refraction/magnification pass over it.
 */
@RequiresApi(api = 33)
public final class SwitchLensRenderer {
    private final RenderNode node = new RenderNode("GlasmioSwitchLens");
    private final RuntimeShader shader;
    private final RenderEffect effect;
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float pad = AndroidUtilities.dpf2(28f);

    public SwitchLensRenderer() {
        String code = AndroidUtilities.readRes(R.raw.glass_switch_lens);
        shader = new RuntimeShader(code);
        effect = RenderEffect.createRuntimeShaderEffect(shader, "img");
        node.setRenderEffect(effect);
        node.setClipToBounds(false);
    }

    /**
     * Draws the lens in the same coordinate space as the Switch canvas.
     *
     * @param centerX   thumb center X in local canvas coordinates
     * @param centerY   thumb center Y in local canvas coordinates
     * @param width     interpolated thumb width
     * @param height    interpolated thumb height
     * @param trackLeft left edge of the 63x28dp track in local coordinates
     * @param trackTop  top edge of the track in local coordinates
     * @param cardColor solid card/window color behind the track
     * @param trackColor current interpolated track color
     * @param tintColor current onColor
     * @param press     lift progress, 0..1
     */
    public void draw(Canvas canvas, float centerX, float centerY, float width, float height,
                     float trackLeft, float trackTop, float trackWidth, float trackHeight,
                     int cardColor, int trackColor, int tintColor, float press) {
        if (width <= 0f || height <= 0f) return;
        float nodeW = width + 2f * pad;
        float nodeH = height + 2f * pad;
        int nw = Math.max(1, (int) Math.ceil(nodeW));
        int nh = Math.max(1, (int) Math.ceil(nodeH));
        node.setPosition(0, 0, nw, nh);

        float originX = centerX - nodeW / 2f;
        float originY = centerY - nodeH / 2f;
        float tx = trackLeft - originX;
        float ty = trackTop - originY;

        Canvas rc = node.beginRecording(nw, nh);
        cardPaint.setColor(cardColor);
        rc.drawRect(0, 0, nw, nh, cardPaint);
        trackPaint.setColor(trackColor);
        float radius = trackHeight / 2f;
        rc.drawRoundRect(tx, ty, tx + trackWidth, ty + trackHeight, radius, radius, trackPaint);
        node.endRecording();

        float p = Math.max(0f, Math.min(1f, press));
        float thickness = AndroidUtilities.dpf2(11f) * (0.72f + 0.55f * p);
        float ta = 0.24f * p;
        shader.setFloatUniform("resolution", nodeW, nodeH);
        shader.setFloatUniform("center", nodeW / 2f, nodeH / 2f);
        shader.setFloatUniform("halfSize", width / 2f, height / 2f);
        shader.setFloatUniform("cornerRadius", height / 2f);
        shader.setFloatUniform("thickness", thickness);
        shader.setFloatUniform("refractIndex", 1.52f);
        shader.setFloatUniform("refractIntensity", 0.72f * (0.45f + 0.75f * p));
        shader.setFloatUniform("magnification", 1.04f + 0.12f * p);
        shader.setFloatUniform("tintColor", Color.red(tintColor) / 255f * ta,
                Color.green(tintColor) / 255f * ta, Color.blue(tintColor) / 255f * ta, ta);
        shader.setFloatUniform("highlightAlpha", 0.34f + 0.30f * p);
        node.setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader, "img"));

        canvas.save();
        canvas.translate(originX, originY);
        canvas.drawRenderNode(node);
        canvas.restore();
    }
}