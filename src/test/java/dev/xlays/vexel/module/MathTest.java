package dev.xlays.vexel.module;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class MathTest {
    @Test
    void projectionPutsForwardPointInTheCenter() {
        Projection p = new Projection(0, 0, 0, 0, 0, 90, 200, 100);
        double[] center = p.project(0, 0, 10);
        assertNotNull(center);
        assertEquals(100.0, center[0], 1e-9);
        assertEquals(50.0, center[1], 1e-9);
    }

    @Test
    void projectionHandlesRightUpAndBehind() {
        Projection p = new Projection(0, 0, 0, 0, 0, 90, 200, 100);
        // Facing +Z, the camera's right is -X. Aspect 2, vertical fov 90.
        assertEquals(150.0, p.project(-10, 0, 10)[0], 1e-9);
        assertEquals(50.0, p.project(10, 0, 10)[0], 1e-9);
        assertEquals(0.0, p.project(0, 10, 10)[1], 1e-9);
        assertNull(p.project(0, 0, -5));
        assertNull(p.project(Double.NaN, 0, 5));
    }

    @Test
    void projectionFollowsYawAndPitch() {
        Projection west = new Projection(0, 0, 0, 90, 0, 70, 320, 240);
        double[] w = west.project(-10, 0, 0);
        assertEquals(160.0, w[0], 1e-9);
        Projection down = new Projection(0, 0, 0, 0, 90, 70, 320, 240);
        double[] d = down.project(0, -10, 0);
        assertEquals(160.0, d[0], 1e-9);
        assertEquals(120.0, d[1], 1e-9);
    }

    @Test
    void projectionRejectsBadParameters() {
        assertThrows(IllegalArgumentException.class, () -> new Projection(0, 0, 0, 0, 0, 0, 100, 100));
        assertThrows(IllegalArgumentException.class, () -> new Projection(0, 0, 0, 0, 0, 70, 0, 100));
    }

    @Test
    void trajectoryFallsAndStopsOnImpact() {
        List<double[]> free = TrajectoryMath.simulate(0, 0, 0, 1, 0, 0, 0.05, 0.99, 10, (a, b, c, d, e, f) -> false);
        assertEquals(11, free.size());
        assertTrue(free.get(10)[1] < 0, "gravity pulls the projectile down");
        assertTrue(free.get(10)[0] > 9, "it keeps moving forward");

        List<double[]> stopped = TrajectoryMath.simulate(0, 0, 0, 1, 0, 0, 0.05, 0.99, 50,
                (x0, y0, z0, x1, y1, z1) -> x1 >= 3);
        // x after each step is 1, 1.99, 2.9701, 3.9404: the fourth step crosses 3, so start + 4 points.
        assertEquals(5, stopped.size());
        assertTrue(stopped.get(4)[0] >= 3 && stopped.get(3)[0] < 3, "the last point is the impact step");
    }

    @Test
    void launchDirectionAndBowPower() {
        double[] south = TrajectoryMath.direction(0, 0);
        assertEquals(1.0, south[2], 1e-9);
        double[] up = TrajectoryMath.direction(0, -90);
        assertEquals(1.0, up[1], 1e-9);
        assertEquals(1.0, TrajectoryMath.bowPower(20), 1e-9);
        assertEquals(1.0, TrajectoryMath.bowPower(100), 1e-9);
        assertTrue(TrajectoryMath.bowPower(5) < TrajectoryMath.bowPower(10));
        assertEquals(0.0, TrajectoryMath.bowPower(-4), 1e-9);
    }

    @Test
    void textSettingKeepsTextAndIgnoresNull() {
        TextSetting t = new TextSetting("List", "a,b");
        t.load(null);
        assertEquals("a,b", t.get());
        t.load("c");
        assertEquals("c", t.get());
        t.set("x".repeat(1000));
        assertEquals(400, t.get().length());
    }
}
