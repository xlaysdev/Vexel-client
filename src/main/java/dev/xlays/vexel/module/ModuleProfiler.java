package dev.xlays.vexel.module;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Smoothed per-module cost of tick and render calls, in milliseconds. Off by default; client thread only. */
public final class ModuleProfiler {
    public record Entry(String name, double tickMs, double renderMs) {
        public double total() {
            return tickMs + renderMs;
        }
    }

    private static final double ALPHA = 0.05;
    private static final Map<String, double[]> STATS = new HashMap<>();
    private static boolean enabled;

    private ModuleProfiler() {
    }

    public static boolean enabled() {
        return enabled;
    }

    public static void setEnabled(boolean on) {
        enabled = on;
        if (!on) {
            STATS.clear();
        }
    }

    public static void record(String name, boolean render, long nanos) {
        double[] s = STATS.computeIfAbsent(name, k -> new double[2]);
        int i = render ? 1 : 0;
        double ms = nanos / 1.0e6;
        s[i] = s[i] == 0.0 ? ms : s[i] + (ms - s[i]) * ALPHA;
    }

    public static List<Entry> top(int limit) {
        List<Entry> list = new ArrayList<>();
        for (Map.Entry<String, double[]> e : STATS.entrySet()) {
            list.add(new Entry(e.getKey(), e.getValue()[0], e.getValue()[1]));
        }
        list.sort(Comparator.comparingDouble(Entry::total).reversed());
        return list.size() > limit ? new ArrayList<>(list.subList(0, Math.max(0, limit))) : list;
    }
}
