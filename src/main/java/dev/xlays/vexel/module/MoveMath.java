package dev.xlays.vexel.module;

/** Movement math without any Minecraft types, so it can be tested alone. */
public final class MoveMath {
    private MoveMath() {
    }

    /**
     * Converts movement input into a horizontal unit direction in world space.
     *
     * <p>Coordinate system: Minecraft's. Yaw 0 faces +Z (south), yaw 90 faces -X (west),
     * angles are in degrees. {@code forward} is positive for forward, {@code strafe} is
     * positive for left. Returns {x, z}; both are 0 when there is no input.
     */
    public static double[] direction(double forward, double strafe, double yawDegrees) {
        if (!Double.isFinite(forward) || !Double.isFinite(strafe) || !Double.isFinite(yawDegrees)
                || (forward == 0 && strafe == 0)) {
            return new double[] {0, 0};
        }
        double yaw = Math.toRadians(yawDegrees);
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);
        double x = -sin * forward + cos * strafe;
        double z = cos * forward + sin * strafe;
        double length = Math.hypot(x, z);
        if (length < 1.0e-9) {
            return new double[] {0, 0};
        }
        return new double[] {x / length, z / length};
    }
}
