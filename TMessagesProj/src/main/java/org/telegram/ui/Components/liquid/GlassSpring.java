package org.telegram.ui.Components.liquid;

import android.view.Choreographer;

/**
 * Small, dependency-free spring integrator matching Compose's {@code spring(dampingRatio, stiffness)}.
 * Values are updated on the UI thread through Choreographer.
 */
public final class GlassSpring {
    public interface Listener {
        void onSpringUpdate(GlassSpring spring);
    }

    private static final float STEP_SEC = 0.001f;

    private final Listener listener;
    private final Choreographer.FrameCallback frameCallback = new Choreographer.FrameCallback() {
        @Override
        public void doFrame(long frameTimeNanos) {
            if (!running) return;
            if (lastFrameNanos == 0) lastFrameNanos = frameTimeNanos - 16_000_000L;
            float dt = (frameTimeNanos - lastFrameNanos) / 1_000_000_000f;
            lastFrameNanos = frameTimeNanos;
            if (dt <= 0f) dt = 0.016f;
            if (dt > 0.05f) dt = 0.05f;

            float remaining = dt;
            while (remaining > 0f) {
                float step = Math.min(STEP_SEC, remaining);
                float springForce = -stiffness * (value - target);
                float damperForce = -2f * damping * (float) Math.sqrt(stiffness) * velocity;
                velocity += (springForce + damperForce) * step;
                value += velocity * step;
                remaining -= step;
            }

            if (Math.abs(value - target) < 0.0008f && Math.abs(velocity) < 0.008f) {
                value = target;
                velocity = 0f;
                running = false;
                listener.onSpringUpdate(GlassSpring.this);
                return;
            }
            listener.onSpringUpdate(GlassSpring.this);
            Choreographer.getInstance().postFrameCallback(this);
        }
    };

    private float value;
    private float velocity;
    private float target;
    private float damping = 0.5f;
    private float stiffness = 300f;
    private long lastFrameNanos;
    private boolean running;

    public GlassSpring(Listener listener) {
        this.listener = listener;
    }

    public float getValue() {
        return value;
    }

    public float getTarget() {
        return target;
    }

    public float getVelocity() {
        return velocity;
    }

    public boolean isRunning() {
        return running;
    }

    public void snapTo(float v) {
        value = v;
        target = v;
        velocity = 0f;
        running = false;
        Choreographer.getInstance().removeFrameCallback(frameCallback);
        listener.onSpringUpdate(this);
    }

    public void animateTo(float newTarget, float dampingRatio, float springStiffness) {
        this.target = newTarget;
        this.damping = Math.max(0.0001f, dampingRatio);
        this.stiffness = Math.max(1f, springStiffness);
        if (!running) {
            running = true;
            lastFrameNanos = 0;
            Choreographer.getInstance().removeFrameCallback(frameCallback);
            Choreographer.getInstance().postFrameCallback(frameCallback);
        }
    }

    public void stop() {
        running = false;
        Choreographer.getInstance().removeFrameCallback(frameCallback);
    }
}