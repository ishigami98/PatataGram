package org.telegram.ui.Components.liquidglass;

/**
 * 240 Hz sub-stepped semi-implicit Euler spring physics solver.
 */
public final class LiquidGlassSpring {

    private float dampingRatio;
    private float stiffness;
    private final float threshold;
    private float value;
    private float velocity;
    private float target;

    public LiquidGlassSpring(float initial, float dampingRatio, float stiffness, float threshold) {
        this.dampingRatio = dampingRatio;
        this.stiffness = stiffness;
        this.threshold = threshold;
        this.value = initial;
        this.target = initial;
    }

    public float getDampingRatio() {
        return dampingRatio;
    }

    public void setDampingRatio(float dampingRatio) {
        this.dampingRatio = dampingRatio;
    }

    public float getStiffness() {
        return stiffness;
    }

    public void setStiffness(float stiffness) {
        this.stiffness = stiffness;
    }

    public float getValue() {
        return value;
    }

    public float getVelocity() {
        return velocity;
    }

    public float getTarget() {
        return target;
    }

    public void setTarget(float target) {
        this.target = target;
    }

    public boolean isRunning() {
        return value != target || velocity != 0.0f;
    }

    public void snap(float v) {
        value = v;
        target = v;
        velocity = 0.0f;
    }

    public void step(float dtSec) {
        if (!isRunning()) {
            return;
        }
        float t = Math.min(dtSec, 0.05f);
        float c = dampingRatio * 2.0f * (float) Math.sqrt(stiffness);
        while (t > 0.0f) {
            float h = Math.min(t, 0.004166667f);
            float a = (-stiffness * (value - target)) - (velocity * c);
            velocity += a * h;
            value += velocity * h;
            t -= h;
        }
        if (Math.abs(value - target) < threshold && Math.abs(velocity) < threshold * 50.0f) {
            snap(target);
        }
    }
}
