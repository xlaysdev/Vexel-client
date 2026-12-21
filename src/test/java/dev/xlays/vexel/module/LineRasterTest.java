package dev.xlays.vexel.module;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LineRasterTest {
    private record Rect(int x0, int y0, int x1, int y1) {
    }

    private static List<Rect> run(double x0, double y0, double x1, double y1, int w, int h) {
        List<Rect> out = new ArrayList<>();
        LineRaster.draw(x0, y0, x1, y1, w, h, (a, b, c, d) -> out.add(new Rect(a, b, c, d)));
        return out;
    }

    private static Set<Long> pixels(List<Rect> rects) {
        Set<Long> set = new HashSet<>();
        for (Rect r : rects) {
            assertTrue(r.x0() <= r.x1() && r.y0() <= r.y1(), "rectangles are ordered");
            for (int x = r.x0(); x <= r.x1(); x++) {
                for (int y = r.y0(); y <= r.y1(); y++) {
                    set.add(((long) x << 32) | (y & 0xFFFFFFFFL));
                }
            }
        }
        return set;
    }

    @Test
    void horizontalLineIsOneRectangle() {
        List<Rect> rects = run(10, 20, 110, 20, 200, 100);
        assertEquals(1, rects.size());
        assertEquals(new Rect(10, 20, 110, 20), rects.get(0));
    }

    @Test
    void verticalLineIsOneRectangleEvenReversed() {
        List<Rect> rects = run(30, 90, 30, 10, 200, 100);
        assertEquals(1, rects.size());
        assertEquals(new Rect(30, 10, 30, 90), rects.get(0));
    }

    @Test
    void diagonalLineCoversEveryStepWithFewRectangles() {
        List<Rect> rects = run(0, 0, 99, 49, 200, 100);
        assertEquals(100, pixels(rects).size(), "one pixel per step along the long axis");
        assertTrue(rects.size() <= 50, "at most min(dx, dy) + 1 rectangles, got " + rects.size());
    }

    @Test
    void lineOutsideTheScreenDrawsNothing() {
        assertTrue(run(-50, -50, -10, -10, 200, 100).isEmpty());
        assertTrue(run(300, 0, 400, 50, 200, 100).isEmpty());
    }

    @Test
    void lineCrossingTheScreenIsClipped() {
        List<Rect> rects = run(-1000, 50, 1000, 50, 200, 100);
        assertEquals(1, rects.size());
        assertEquals(new Rect(0, 50, 199, 50), rects.get(0));
        for (Rect r : run(-5000, -3000, 5000, 4000, 200, 100)) {
            assertTrue(r.x0() >= 0 && r.y0() >= 0 && r.x1() <= 199 && r.y1() <= 99, "inside the screen: " + r);
        }
    }

    @Test
    void nonFiniteAndEmptyInputDrawNothingOrOnePixel() {
        assertTrue(run(Double.NaN, 0, 10, 10, 200, 100).isEmpty());
        assertTrue(run(0, 0, Double.POSITIVE_INFINITY, 10, 200, 100).isEmpty());
        assertTrue(run(0, 0, 10, 10, 0, 100).isEmpty());
        assertEquals(1, run(5, 5, 5, 5, 200, 100).size());
    }
}
