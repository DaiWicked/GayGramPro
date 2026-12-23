package org.telegram.ui.Components.liquid;

import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import org.telegram.messenger.AndroidUtilities;

/** Forwards touches that land inside a native Switch's 63x28dp hot zone to its press controller. */
public class SwitchTouchForwarder {
    private final View switchView;
    private final int touchSlop;
    private boolean active;
    private float downX;
    private float downY;
    private float lastX;
    private boolean dragConsumed;

    public SwitchTouchForwarder(View switchView) {
        this.switchView = switchView;
        this.touchSlop = ViewConfiguration.get(switchView.getContext()).getScaledTouchSlop();
    }

    public boolean onDispatchTouchEvent(MotionEvent ev) {
        if (switchView == null || switchView.getVisibility() != android.view.View.VISIBLE || !switchView.isEnabled()) {
            return false;
        }
        final int action = ev.getActionMasked();
        final float x = ev.getX();
        final float y = ev.getY();
        if (action == MotionEvent.ACTION_DOWN) {
            float pad = AndroidUtilities.dp(6);
            active = x >= switchView.getLeft() - pad && x <= switchView.getRight() + pad
                    && y >= switchView.getTop() - pad && y <= switchView.getBottom() + pad;
            dragConsumed = false;
            android.util.Log.d("GlasmioSwitch", "forward active=" + active + " x=" + x + " y=" + y);
            if (active) {
                downX = lastX = x;
                downY = y;
                if (switchView instanceof org.telegram.ui.Components.Switch) {
                    ((org.telegram.ui.Components.Switch) switchView).beginGlasmioPress();
                }
            }
            return false;
        }
        if (!active) return false;
        if (action == MotionEvent.ACTION_MOVE) {
            float dx = x - downX;
            float dy = y - downY;
            if (Math.abs(dy) > touchSlop * 1.3f && Math.abs(dy) > Math.abs(dx)) {
                cancel();
                return false;
            }
            float drag = x - lastX;
            lastX = x;
            if (Math.abs(dx) > touchSlop) dragConsumed = true;
            if (switchView instanceof org.telegram.ui.Components.Switch) {
                ((org.telegram.ui.Components.Switch) switchView).dragGlasmioPress(drag);
            }
            return dragConsumed;
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            boolean consume = dragConsumed;
            if (switchView instanceof org.telegram.ui.Components.Switch) {
                org.telegram.ui.Components.Switch sw = (org.telegram.ui.Components.Switch) switchView;
                if (action == MotionEvent.ACTION_CANCEL || Math.abs(x - downX) > touchSlop * 2.5f || Math.abs(y - downY) > touchSlop * 2.5f) {
                    sw.cancelGlasmioPress();
                    consume = true;
                } else {
                    sw.endGlasmioPress();
                }
            }
            active = false;
            dragConsumed = false;
            return consume;
        }
        return false;
    }

    private void cancel() {
        active = false;
        dragConsumed = false;
        if (switchView instanceof org.telegram.ui.Components.Switch) {
            ((org.telegram.ui.Components.Switch) switchView).cancelGlasmioPress();
        }
    }
}