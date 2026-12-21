package dev.xlays.vexel.module;

/**
 * Projects world positions to screen pixels for a camera, with no Minecraft types.
 *
 * <p>Coordinate system: Minecraft's. Y is up, yaw 0 faces +Z, yaw 90 faces -X, pitch is positive
 * when looking down, angles are in degrees. The field of view is the vertical one, as in the
 * game's FOV option.
 */
public final class Projection {
    private static final double NEAR = 0.05;

    private final double cx;
    private final double cy;
    private final double cz;
    private final double fx;
    private final double fy;
    private final double fz;
    private final double rx;
    private final double ry;
    private final double rz;
    private final double ux;
    private final double uy;
    private final double uz;
    private final double focal;
    private final double aspect;
    private final double halfWidth;
    private final double halfHeight;

    public Projection(double camX, double camY, double camZ, double yawDegrees, double pitchDegrees,
                      double verticalFovDegrees, double screenWidth, double screenHeight) {
        if (!(screenWidth > 0) || !(screenHeight > 0)) {
            throw new IllegalArgumentException("screen size must be positive");
        }
        if (!(verticalFovDegrees > 0) || verticalFovDegrees >= 180) {
            throw new IllegalArgumentException("fov must be in (0, 180)");
        }
        this.cx = camX;
        this.cy = camY;
        this.cz = camZ;
        double yaw = Math.toRadians(yawDegrees);
        double pitch = Math.toRadians(pitchDegrees);
        this.fx = -Math.sin(yaw) * Math.cos(pitch);
        this.fy = -Math.sin(pitch);
        this.fz = Math.cos(yaw) * Math.cos(pitch);
        this.rx = -Math.cos(yaw);
        this.ry = 0;
        this.rz = -Math.sin(yaw);
        this.ux = ry * fz - rz * fy;
        this.uy = rz * fx - rx * fz;
        this.uz = rx * fy - ry * fx;
        this.focal = 1.0 / Math.tan(Math.toRadians(verticalFovDegrees) / 2.0);
        this.aspect = screenWidth / screenHeight;
        this.halfWidth = screenWidth / 2.0;
        this.halfHeight = screenHeight / 2.0;
    }

    /** Returns {x, y} in pixels (y grows downward), or null if the point is behind the camera or not finite. */
    public double[] project(double x, double y, double z) {
        double[] out = new double[2];
        return project(x, y, z, out) ? out : null;
    }

    /**
     * Same as {@link #project(double, double, double)} but writes into {@code out} (length 2) so
     * hot paths do not allocate. Returns false, leaving {@code out} unspecified, if there is no
     * valid screen position.
     */
    public boolean project(double x, double y, double z, double[] out) {
        double dx = x - cx;
        double dy = y - cy;
        double dz = z - cz;
        double depth = dx * fx + dy * fy + dz * fz;
        if (!Double.isFinite(depth) || depth < NEAR) {
            return false;
        }
        double right = dx * rx + dy * ry + dz * rz;
        double up = dx * ux + dy * uy + dz * uz;
        double sx = halfWidth + (right / depth) * (focal / aspect) * halfWidth;
        double sy = halfHeight - (up / depth) * focal * halfHeight;
        if (!Double.isFinite(sx) || !Double.isFinite(sy)) {
            return false;
        }
        out[0] = sx;
        out[1] = sy;
        return true;
    }
}
