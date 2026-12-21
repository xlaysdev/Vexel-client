package dev.xlays.vexel.module;

import java.util.ArrayList;
import java.util.List;

/** Projectile flight prediction with no Minecraft types. */
public final class TrajectoryMath {
    private TrajectoryMath() {
    }

    /** Reports whether the straight segment between two points hits something solid. */
    @FunctionalInterface
    public interface Collision {
        boolean blocked(double x0, double y0, double z0, double x1, double y1, double z1);
    }

    /**
     * Steps a projectile forward one tick at a time: move by the velocity, then apply drag, then
     * subtract gravity, which is the order vanilla projectiles use. Returns the visited points,
     * starting with the launch point. If a step hits something, its end point is the last one.
     */
    public static List<double[]> simulate(double x, double y, double z, double vx, double vy, double vz,
                                          double gravity, double drag, int maxSteps, Collision collision) {
        List<double[]> points = new ArrayList<>();
        points.add(new double[] {x, y, z});
        for (int i = 0; i < maxSteps; i++) {
            double nx = x + vx;
            double ny = y + vy;
            double nz = z + vz;
            boolean hit = collision.blocked(x, y, z, nx, ny, nz);
            points.add(new double[] {nx, ny, nz});
            if (hit) {
                break;
            }
            x = nx;
            y = ny;
            z = nz;
            vx *= drag;
            vy = vy * drag - gravity;
            vz *= drag;
        }
        return points;
    }

    /** Launch direction from a Minecraft yaw and pitch, as {x, y, z}. */
    public static double[] direction(double yawDegrees, double pitchDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        double pitch = Math.toRadians(pitchDegrees);
        return new double[] {-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch)};
    }

    /** Bow launch power from ticks of draw: 0 to 1, using vanilla's easing. */
    public static double bowPower(int ticksUsed) {
        double f = Math.max(0, ticksUsed) / 20.0;
        f = (f * f + f * 2.0) / 3.0;
        return Math.min(1.0, f);
    }
}
