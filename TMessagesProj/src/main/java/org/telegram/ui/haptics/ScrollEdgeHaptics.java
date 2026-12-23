package org.telegram.ui.haptics;

import android.view.MotionEvent;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.WeakHashMap;

/**
 * Passive touch observer for RecyclerView-based lists: fires {@link HapticIntent#EDGE}
 * when the user is actively dragging and keeps pulling against the top or bottom edge.
 *
 * It never consumes events and never intercepts, so scrolling and overscroll behave exactly
 * as before. Inertial flings are excluded automatically because they happen after ACTION_UP,
 * when we are no longer tracking a finger.
 */
public final class ScrollEdgeHaptics {

    private static final float MIN_PULL_DISTANCE_DP = 6f;
    private static final WeakHashMap<RecyclerView, ScrollEdgeHaptics> ATTACHED = new WeakHashMap<>();

    private final RecyclerView listView;
    private final float minPullDistancePx;
    private boolean tracking;
    private float lastY;
    private boolean firedInCurrentDirection;

    private ScrollEdgeHaptics(RecyclerView listView) {
        this.listView = listView;
        this.minPullDistancePx = MIN_PULL_DISTANCE_DP * listView.getResources().getDisplayMetrics().density;
    }

    public static void attach(RecyclerView listView) {
        if (listView == null) {
            return;
        }
        synchronized (ATTACHED) {
            if (ATTACHED.containsKey(listView)) {
                return;
            }
            ScrollEdgeHaptics detector = new ScrollEdgeHaptics(listView);
            ATTACHED.put(listView, detector);
            listView.addOnItemTouchListener(detector.itemTouchListener);
        }
    }

    private final RecyclerView.OnItemTouchListener itemTouchListener = new RecyclerView.OnItemTouchListener() {
        @Override
        public boolean onInterceptTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {
            observe(rv, e);
            return false;
        }

        @Override
        public void onTouchEvent(@NonNull RecyclerView rv, @NonNull MotionEvent e) {
            // Intentionally empty: we only observe during interception, never consume.
        }

        @Override
        public void onRequestDisallowInterceptTouchEvent(boolean disallowIntercept) {
        }
    };

    private void observe(RecyclerView rv, MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                tracking = true;
                firedInCurrentDirection = false;
                lastY = e.getY();
                break;
            case MotionEvent.ACTION_MOVE: {
                if (!tracking) {
                    break;
                }
                if (e.getPointerCount() > 1) {
                    tracking = false;
                    break;
                }
                float y = e.getY();
                float dy = y - lastY;
                if (Math.abs(dy) < minPullDistancePx) {
                    break;
                }
                lastY = y;
                // Finger moving up (dy < 0) requests scrolling toward the bottom (+1).
                int direction = dy < 0 ? 1 : -1;
                if (!rv.canScrollVertically(direction)) {
                    if (!firedInCurrentDirection) {
                        firedInCurrentDirection = true;
                        HapticManager.perform(listView, HapticIntent.EDGE);
                    }
                } else {
                    firedInCurrentDirection = false;
                }
                break;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                tracking = false;
                firedInCurrentDirection = false;
                break;
            default:
                break;
        }
    }
}