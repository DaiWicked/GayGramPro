package org.telegram.ui.Components.liquid;

import android.annotation.SuppressLint;
import android.view.MotionEvent;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;

/**
 * Native equivalent of Glasmio GlassSurface's InteractiveHighlight for the 44dp ActionBar back
 * button: press/glow/touch-follow springs, press scale (expands instead of shrinking) and an
 * optional press progress callback for the glass drawable.
 */
public class GlassBackButtonFeedback implements View.OnTouchListener {
    public interface Listener {
        void onFeedback(float pressProgress, float glowProgress, float dissipation, float touchX, float touchY, boolean dark);
    }

    private final View view;
    private final Listener listener;
    private final GlassSpring pressSpring;
    private final GlassSpring glowSpring;
    private final GlassSpring dissipationSpring;
    private final GlassSpring posXSpring;
    private final GlassSpring posYSpring;

    private boolean pressed;
    private float downX;
    private float downY;
    private float currentX;
    private float currentY;

    @SuppressLint("ClickableViewAccessibility")
    public GlassBackButtonFeedback(View view, Listener listener) {
        this.view = view;
        this.listener = listener;
        pressSpring = new GlassSpring(s -> apply());
        glowSpring = new GlassSpring(s -> apply());
        dissipationSpring = new GlassSpring(s -> apply());
        posXSpring = new GlassSpring(s -> apply());
        posYSpring = new GlassSpring(s -> apply());
        view.setPivotX(AndroidUtilities.dp(27f));
        view.setPivotY(AndroidUtilities.dp(27f));
        view.setOnTouchListener(this);
    }

    @Override
    public boolean onTouch(View v, MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pressed = true;
                downX = currentX = event.getX();
                downY = currentY = event.getY();
                posXSpring.snapTo(downX);
                posYSpring.snapTo(downY);
                pressSpring.animateTo(1f, 0.5f, 300f);
                glowSpring.animateTo(1f, 1f, 3947.8418f);
                dissipationSpring.snapTo(0f);
                apply();
                break;
            case MotionEvent.ACTION_MOVE:
                if (pressed) {
                    currentX = event.getX();
                    currentY = event.getY();
                    posXSpring.animateTo(currentX, 0.5f, 300f);
                    posYSpring.animateTo(currentY, 0.5f, 300f);
                    float margin = AndroidUtilities.dpf2(12f);
                    if (currentX < -margin || currentY < -margin || currentX > v.getWidth() + margin || currentY > v.getHeight() + margin) {
                        cancelPress();
                    }
                }
                break;
            case MotionEvent.ACTION_UP:
                if (pressed) {
                    pressed = false;
                    release();
                }
                break;
            case MotionEvent.ACTION_CANCEL:
                if (pressed) {
                    pressed = false;
                }
                release();
                break;
        }
        return false;
    }

    private void release() {
        pressSpring.animateTo(0f, 0.5f, 300f);
        glowSpring.animateTo(0f, 1f, 157.91367f);
        dissipationSpring.animateTo(1f, 1f, 157.91367f);
        posXSpring.animateTo(downX, 0.5f, 300f);
        posYSpring.animateTo(downY, 0.5f, 300f);
    }

    public void cancelPress() {
        if (!pressed) return;
        pressed = false;
        release();
    }

    public void detach() {
        pressSpring.stop();
        glowSpring.stop();
        dissipationSpring.stop();
        posXSpring.stop();
        posYSpring.stop();
        view.setScaleX(1f);
        view.setScaleY(1f);
        view.setTranslationX(0f);
        view.setTranslationY(0f);
        view.setForeground(null);
    }

    private void apply() {
        float press = pressSpring.getValue();
        float glow = glowSpring.getValue();
        float dissipation = dissipationSpring.getValue();
        float w = Math.max(1f, view.getWidth());
        float h = Math.max(1f, view.getHeight());
        float visual = AndroidUtilities.dpf2(44f);
        float lift = AndroidUtilities.dpf2(16f) / Math.max(1f, visual);
        float scale = 1f + lift * press;

        float offsetX = posXSpring.getValue() - downX;
        float offsetY = posYSpring.getValue() - downY;
        float maxOffset = Math.max(1f, visual);
        float tx = maxOffset * (float) Math.tanh(0.05f * offsetX / maxOffset);
        float ty = maxOffset * (float) Math.tanh(0.05f * offsetY / maxOffset);
        float maxDragScale = AndroidUtilities.dpf2(4f) / Math.max(1f, visual);
        double angle = Math.atan2(offsetY, offsetX);
        float stretchX = maxDragScale * Math.abs((float) Math.cos(angle) * offsetX / Math.max(1f, visual));
        float stretchY = maxDragScale * Math.abs((float) Math.sin(angle) * offsetY / Math.max(1f, visual));

        view.setScaleX(scale + stretchX);
        view.setScaleY(scale + stretchY);
        view.setTranslationX(tx);
        view.setTranslationY(ty);

        if (listener != null) {
            listener.onFeedback(press, glow, dissipation, posXSpring.getValue(), posYSpring.getValue(), Theme.isCurrentThemeDark());
        }
    }
}