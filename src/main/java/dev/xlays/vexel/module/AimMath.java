package dev.xlays.vexel.module;

/**
 * Rotation math for bots. Minecraft convention: yaw 0 looks toward +Z (south), increasing yaw turns
 * clockwise seen from above (toward -X); pitch is positive looking down. Angles are degrees.
 */
public final class AimMath {
    private AimMath() {
    }

    /** Yaw that looks along the horizontal direction (dx, dz). */
    public static float yawTo(double dx, double dz) {
        return (float) (Math.toDegrees(Math.atan2(-dx, dz)));
    }

    /** Pitch that looks along (dx, dy, dz); positive is down. */
    public static float pitchTo(double dx, double dy, double dz) {
        return (float) (-Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
    }

    /** Shortest signed angle from {@code from} to {@code to}, in -180..180. */
    public static float delta(float from, float to) {
        float d = (to - from) % 360.0f;
        if (d > 180.0f) {
            d -= 360.0f;
        } else if (d < -180.0f) {
            d += 360.0f;
        }
        return d;
    }

    /** Turns {@code current} toward {@code target} by at most {@code maxStep} degrees. */
    public static float step(float current, float target, float maxStep) {
        float d = delta(current, target);
        float limit = Math.max(0.0f, maxStep);
        return current + Math.max(-limit, Math.min(limit, d));
    }

    /** How many ticks ahead to aim at a moving target: distance over closing speed, capped. */
    public static double leadTicks(double distance, double speedBlocksPerTick, double maxTicks) {
        double speed = Math.max(0.5, speedBlocksPerTick);
        return Math.max(0.0, Math.min(maxTicks, distance / speed));
    }
}
