package org.telegram.ui.Components.liquid;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.RuntimeShader;
import android.graphics.drawable.Drawable;
import android.os.Build;

/**
 * Draws the native ActionBar back button glass (including its press depth) and applies
 * Glasmio's vibrant press highlight effect on top while the finger is down.
 * The effect is the same two-layer AndroidColorMatrix transfer used by
 * Glasmio PressHighlightRenderer#effect: a darkening/contrast "big" glow and a bright
 * Gaussian "little" glow derived from the sampled material colour.
 */
public class GlasmioPressGlowDrawable extends Drawable {
    private static final String SHADER = "" +
            "float3 glassLinearToNativeGamma(float3 value) {\n" +
            "    half3 v = half3(value);\n" +
            "    half3 magnitude = abs(v);\n" +
            "    half3 encoded = mix(\n" +
            "        half(1.055) * pow(max(magnitude, half3(0.0031308)), half3(0.41666666)) - half(0.055),\n" +
            "        half(12.92) * magnitude,\n" +
            "        step(magnitude, half3(0.0031308)));\n" +
            "    return float3(sign(v) * encoded);\n" +
            "}\n" +
            "float3 glassNativeGammaToLinear(float3 value) {\n" +
            "    half3 v = half3(value);\n" +
            "    half3 magnitude = abs(v);\n" +
            "    half3 decoded = mix(\n" +
            "        pow((max(magnitude, half3(0.04045)) + half(0.055)) * half(0.9478673), half3(2.4)),\n" +
            "        magnitude * half(0.07739938),\n" +
            "        step(magnitude, half3(0.04045)));\n" +
            "    return float3(sign(v) * decoded);\n" +
            "}\n" +
            "float3 glassWorkingToNativeGamma(float3 straightWorkingRgb) {\n" +
            "    return glassLinearToNativeGamma(toLinearSrgb(straightWorkingRgb));\n" +
            "}\n" +
            "float3 glassNativeGammaToWorking(float3 straightNativeRgb) {\n" +
            "    return fromLinearSrgb(glassNativeGammaToLinear(straightNativeRgb));\n" +
            "}\n" +
            "float4 glassWorkingToNativeGammaPremul(float4 value) {\n" +
            "    return float4(glassWorkingToNativeGamma(value.rgb / max(value.a, .000001)) * value.a, value.a);\n" +
            "}\n" +
            "float4 glassNativeGammaToWorkingPremul(float4 value) {\n" +
            "    return float4(glassNativeGammaToWorking(value.rgb / max(value.a, .000001)) * value.a, value.a);\n" +
            "}\n" +
            "float4 nativeVibrantColorMatrixApply(float4 mask, float4 sampledBackdrop,\n" +
            "    float4 row0, float4 row1, float4 row2, float4 row3, float4 bias, float2 clampParameters) {\n" +
            "    float4 inputColor = float4(sampledBackdrop.rgb / max(sampledBackdrop.a, 0.000001), sampledBackdrop.a);\n" +
            "    float4 transformed = float4(dot(row0, inputColor), dot(row1, inputColor),\n" +
            "        dot(row2, inputColor), dot(row3, inputColor)) + bias;\n" +
            "    float matrixAlpha = clamp(transformed.a, 0.0, 1.0);\n" +
            "    float4 result = float4(transformed.rgb * matrixAlpha, matrixAlpha) * mask.a;\n" +
            "    if (clampParameters.x > 0.0) {\n" +
            "        float3 straight = result.rgb / max(result.a, 0.000001);\n" +
            "        if (clampParameters.y > 0.0) {\n" +
            "            float maximum = max(max(straight.r, straight.g), straight.b);\n" +
            "            if (maximum > clampParameters.x) straight *= clampParameters.x / maximum;\n" +
            "        } else {\n" +
            "            straight = clamp(straight, float3(-0.75), float3(clampParameters.x));\n" +
            "        }\n" +
            "        result.rgb = straight * result.a;\n" +
            "    }\n" +
            "    return result;\n" +
            "}\n" +
            "float4 nativeVibrantColorMatrixApplyOver(float4 mask, float4 sampledBackdrop, float4 destination,\n" +
            "    float4 row0, float4 row1, float4 row2, float4 row3, float4 bias, float2 clampParameters) {\n" +
            "    float4 source = nativeVibrantColorMatrixApply(mask, sampledBackdrop,\n" +
            "        row0, row1, row2, row3, bias, clampParameters);\n" +
            "    return source + destination * (1.0 - source.a);\n" +
            "}\n" +
            "half4 nativeApplyPressGlow(half4 target, float bigOpacity, float littleOpacity, float gain) {\n" +
            "    float4 result = float4(target);\n" +
            "    result = nativeVibrantColorMatrixApplyOver(float4(0.0, 0.0, 0.0, bigOpacity), result, result,\n" +
            "        float4(1.1575000286, -0.1430999935, -0.0143999998, 0.0),\n" +
            "        float4(-0.0425000004, 1.0569999218, -0.0144999996, 0.0),\n" +
            "        float4(-0.0425999984, -0.1429999918, 1.1855999231, 0.0),\n" +
            "        float4(0.0, 0.0, 0.0, 1.0), float4(.0499999970, .0499999970, .0499999970, 0.0), float2(0.0, 0.0));\n" +
            "    result = nativeVibrantColorMatrixApplyOver(float4(0.0, 0.0, 0.0, littleOpacity), result, result,\n" +
            "        float4(float3(1.3937, -0.3577, -0.0360) * gain, 0.0),\n" +
            "        float4(float3(-0.1063, 1.1424, -0.0361) * gain, 0.0),\n" +
            "        float4(float3(-0.1064, -0.3575, 1.4639) * gain, 0.0),\n" +
            "        float4(0.0, 0.0, 0.0, 1.0), float4(0.0), float2(0.0, 0.0));\n" +
            "    return half4(result);\n" +
            "}\n" +
            "uniform float2 pressCenter;\n" +
            "uniform float2 pressRadius;\n" +
            "uniform float2 pressOpacity;\n" +
            "uniform float pressDodgeGain;\n" +
            "uniform float4 pressBounds;\n" +
            "uniform float pressRoundBounds;\n" +
            "float nativePressBigMask(float2 p) {\n" +
            "    if (pressRoundBounds > 0.5) {\n" +
            "        float2 halfSize = max((pressBounds.zw - pressBounds.xy) * 0.5, float2(0.0001));\n" +
            "        float2 local = (p - pressBounds.xy - halfSize) / halfSize;\n" +
            "        return clamp(0.5 + (1.0 - length(local)) * min(halfSize.x, halfSize.y), 0.0, 1.0);\n" +
            "    }\n" +
            "    return step(pressBounds.x, p.x) * step(pressBounds.y, p.y)\n" +
            "        * step(p.x, pressBounds.z) * step(p.y, pressBounds.w);\n" +
            "}\n" +
            "float nativePressShadow(float2 p) {\n" +
            "    float normalizedDistance = length((p - pressCenter) / max(pressRadius, float2(0.0001)));\n" +
            "    float x = min(normalizedDistance, 5.0);\n" +
            "    float z = x * x;\n" +
            "    float integral = 3.32834397e-16;\n" +
            "    integral = integral * z + 9.64113704e-14;\n" +
            "    integral = integral * z + 2.17530282e-11;\n" +
            "    integral = integral * z + 3.68878572e-9;\n" +
            "    integral = integral * z + 4.48217776e-7;\n" +
            "    integral = integral * z + 0.0000364921361;\n" +
            "    integral = integral * z + 0.00179845968;\n" +
            "    integral = integral * z + 0.0451020040;\n" +
            "    integral = integral * z + 0.393469334;\n" +
            "    return clamp(exp(-0.5 * z) * integral, 0.0, 1.0);\n" +
            "}\n" +
            "uniform shader content;\n" +
            "half4 main(float2 p) {\n" +
            "    half4 target = half4(glassWorkingToNativeGammaPremul(float4(content.eval(p))));\n" +
            "    float bigMask = pressOpacity.x * nativePressBigMask(p);\n" +
            "    float littleMask = pressOpacity.y * nativePressShadow(p);\n" +
            "    return half4(glassNativeGammaToWorkingPremul(float4(nativeApplyPressGlow(target, bigMask, littleMask, pressDodgeGain))));\n" +
            "}\n";

    private Drawable content;
    private int materialInset;
    private float pressGlow;
    private float pressDissipation;
    private float pressTouchX;
    private float pressTouchY;
    private boolean pressDark;
    private boolean hasPress;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private RenderNode renderNode;
    private RuntimeShader shader;
    private RenderEffect effect;

    public void setContent(Drawable drawable, int inset) {
        content = drawable;
        materialInset = inset;
        if (content != null) {
            content.setCallback(getCallback());
        }
        invalidateSelf();
    }

    @Override
    public void setCallback(Callback cb) {
        super.setCallback(cb);
        if (content != null) {
            content.setCallback(cb);
        }
    }

    @Override
    public boolean setVisible(boolean visible, boolean restart) {
        final boolean changed = super.setVisible(visible, restart);
        if (content != null) {
            content.setVisible(visible, restart);
        }
        return changed;
    }

    public void setGlow(float glow, float dissipation, float touchX, float touchY, boolean dark) {
        pressGlow = glow;
        pressDissipation = dissipation;
        pressTouchX = touchX;
        pressTouchY = touchY;
        pressDark = dark;
        if (glow > 0.001f) {
            hasPress = true;
        } else if (dissipation <= 0.001f) {
            hasPress = false;
        }
        invalidateSelf();
    }

    public void clearGlow() {
        pressGlow = 0f;
        pressDissipation = 0f;
        hasPress = false;
        invalidateSelf();
    }

    @Override
    public void draw(Canvas canvas) {
        if (content == null) {
            return;
        }
        final android.graphics.Rect bounds = getBounds();
        if (bounds.isEmpty()) {
            return;
        }
        if (Build.VERSION.SDK_INT < 33 || !canvas.isHardwareAccelerated() || (!hasPress && pressGlow <= 0.001f)) {
            content.setBounds(bounds);
            content.draw(canvas);
            return;
        }
        try {
            final int w = bounds.width();
            final int h = bounds.height();
            if (renderNode == null) {
                renderNode = new RenderNode("GlasmioBackPressGlow");
                shader = new RuntimeShader(SHADER);
                effect = RenderEffect.createRuntimeShaderEffect(shader, "content");
            }
            renderNode.setPosition(0, 0, w, h);
            Canvas rc = renderNode.beginRecording();
            content.setBounds(0, 0, w, h);
            content.draw(rc);
            renderNode.endRecording();

            final float inset = materialInset;
            final float left = inset;
            final float top = inset;
            final float right = Math.max(left + 1f, w - inset);
            final float bottom = Math.max(top + 1f, h - inset);
            final float width = right - left;
            final float height = bottom - top;
            float cx = pressTouchX - bounds.left;
            float cy = pressTouchY - bounds.top;
            cx = Math.max(left, Math.min(right, cx));
            cy = Math.max(top, Math.min(bottom, cy));
            final float dissipation = Math.max(0f, Math.min(1f, pressDissipation));
            final float expansion = 1f + 3f * dissipation;
            final float radius = Math.min(width, height) * 0.75f * expansion;
            final float opacity = Math.max(0f, Math.min(1f, pressGlow));
            final float bigOpacity = opacity;
            final float littleOpacity = opacity;
            final float dodgeGain = pressDark ? 4f : 1f / (1f - 0.4f);

            shader.setFloatUniform("pressCenter", cx, cy);
            shader.setFloatUniform("pressRadius", radius, radius);
            shader.setFloatUniform("pressOpacity", bigOpacity, littleOpacity);
            shader.setFloatUniform("pressDodgeGain", dodgeGain);
            shader.setFloatUniform("pressBounds", left, top, right, bottom);
            shader.setFloatUniform("pressRoundBounds", 1f);

            renderNode.setRenderEffect((hasPress || pressGlow > 0.001f) ? effect : null);
            canvas.save();
            canvas.translate(bounds.left, bounds.top);
            canvas.drawRenderNode(renderNode);
            canvas.restore();
        } catch (Throwable t) {
            content.setBounds(bounds);
            content.draw(canvas);
        }
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }

    @Override
    public void setAlpha(int alpha) {
        paint.setAlpha(alpha);
        if (content != null) {
            content.setAlpha(alpha);
        }
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        paint.setColorFilter(colorFilter);
        if (content != null) {
            content.setColorFilter(colorFilter);
        }
        invalidateSelf();
    }
}
