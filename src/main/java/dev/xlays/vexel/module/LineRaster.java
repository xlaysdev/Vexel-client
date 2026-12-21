package dev.xlays.vexel.module;

/**
 * Turns a line into a small number of filled rectangles instead of one rectangle per pixel.
 * The line is first clipped to the screen, then split into runs of pixels that share a row
 * (for mostly horizontal lines) or a column (for mostly vertical ones). The number of
 * rectangles is at most min(|dx|, |dy|) + 1 instead of max(|dx|, |dy|) + 1.
 */
public final class LineRaster {
    private LineRaster() {
    }

    /** Receives one inclusive pixel rectangle with x0 <= x1 and y0 <= y1. */
    @FunctionalInterface
    public interface Sink {
        void rect(int x0, int y0, int x1, int y1);
    }

    public static void draw(double x0, double y0, double x1, double y1, int width, int height, Sink sink) {
        if (width <= 0 || height <= 0 || !Double.isFinite(x0) || !Double.isFinite(y0)
                || !Double.isFinite(x1) || !Double.isFinite(y1)) {
            return;
        }
        // Liang-Barsky clip against [0, width-1] x [0, height-1].
        double dx = x1 - x0;
        double dy = y1 - y0;
        double t0 = 0.0;
        double t1 = 1.0;
        double[] p = {-dx, dx, -dy, dy};
        double[] q = {x0, (width - 1) - x0, y0, (height - 1) - y0};
        for (int i = 0; i < 4; i++) {
            if (p[i] == 0.0) {
                if (q[i] < 0.0) {
                    return;
                }
                continue;
            }
            double r = q[i] / p[i];
            if (p[i] < 0.0) {
                if (r > t1) {
                    return;
                }
                t0 = Math.max(t0, r);
            } else {
                if (r < t0) {
                    return;
                }
                t1 = Math.min(t1, r);
            }
        }
        int ax = (int) Math.round(x0 + t0 * dx);
        int ay = (int) Math.round(y0 + t0 * dy);
        int bx = (int) Math.round(x0 + t1 * dx);
        int by = (int) Math.round(y0 + t1 * dy);
        runs(ax, ay, bx, by, sink);
    }

    private static void runs(int ax, int ay, int bx, int by, Sink sink) {
        int dx = bx - ax;
        int dy = by - ay;
        int n = Math.max(Math.abs(dx), Math.abs(dy));
        if (n == 0) {
            sink.rect(ax, ay, ax, ay);
            return;
        }
        if (Math.abs(dx) >= Math.abs(dy)) {
            int step = dx > 0 ? 1 : -1;
            int runStart = ax;
            int runY = ay;
            for (int i = 1; i <= n; i++) {
                int x = ax + i * step;
                int y = ay + (int) Math.round((double) dy * i / n);
                if (y != runY) {
                    sink.rect(Math.min(runStart, x - step), runY, Math.max(runStart, x - step), runY);
                    runStart = x;
                    runY = y;
                }
            }
            sink.rect(Math.min(runStart, bx), runY, Math.max(runStart, bx), runY);
        } else {
            int step = dy > 0 ? 1 : -1;
            int runStart = ay;
            int runX = ax;
            for (int i = 1; i <= n; i++) {
                int y = ay + i * step;
                int x = ax + (int) Math.round((double) dx * i / n);
                if (x != runX) {
                    sink.rect(runX, Math.min(runStart, y - step), runX, Math.max(runStart, y - step));
                    runStart = y;
                    runX = x;
                }
            }
            sink.rect(runX, Math.min(runStart, by), runX, Math.max(runStart, by));
        }
    }
}
