package dev.xlays.vexel.module;

/** Facing direction from a Minecraft yaw (0 = south/+Z, 90 = west/-X, 180 = north/-Z, 270 = east/+X). */
public final class Compass {
    private static final String[] NAMES = {
        "South", "South-West", "West", "North-West", "North", "North-East", "East", "South-East"
    };

    private Compass() {
    }

    public static String direction(double yawDegrees) {
        if (!Double.isFinite(yawDegrees)) {
            return "Unknown";
        }
        double normalized = ((yawDegrees % 360.0) + 360.0) % 360.0;
        int index = (int) Math.floor(normalized / 45.0 + 0.5) % 8;
        return NAMES[index];
    }
}
