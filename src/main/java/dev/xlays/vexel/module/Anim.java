package dev.xlays.vexel.module;

/** Small animation helpers that do not depend on the game. */
public final class Anim {
    private Anim() {
    }

    /**
     * Moves {@code current} toward {@code target} exponentially. {@code rate} is roughly "per second":
     * higher is faster. Frame-rate independent; never overshoots; snaps when very close.
     */
    public static float approach(float current, float target, float rate, float dtSeconds) {
        if (!(dtSeconds > 0.0f) || !Float.isFinite(current) || !Float.isFinite(target)) {
            return Float.isFinite(target) ? target : 0.0f;
        }
        float k = 1.0f - (float) Math.exp(-Math.max(0.0f, rate) * Math.min(dtSeconds, 0.25f));
        float next = current + (target - current) * k;
        return Math.abs(target - next) < 0.001f ? target : next;
    }

    /** Smooth start and end for a 0 to 1 progress value. */
    public static float easeInOut(float t) {
        float c = Math.max(0.0f, Math.min(1.0f, t));
        return c * c * (3.0f - 2.0f * c);
    }

    /** Fast start, slow end. */
    public static float easeOut(float t) {
        float c = Math.max(0.0f, Math.min(1.0f, t));
        float inv = 1.0f - c;
        return 1.0f - inv * inv * inv;
    }
}
