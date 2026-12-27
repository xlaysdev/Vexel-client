package dev.xlays.vexel.module;

/** Counts clicks per second over a sliding one-second window, without allocating. */
public final class ClickCounter {
    private static final int CAPACITY = 128;
    private static final long WINDOW_MS = 1000L;

    private final long[] times = new long[CAPACITY];
    private int head;
    private int size;

    public void record(long nowMillis) {
        if (size == CAPACITY) {
            head = (head + 1) % CAPACITY;
            size--;
        }
        times[(head + size) % CAPACITY] = nowMillis;
        size++;
    }

    /** Clicks recorded in the last second before {@code nowMillis}. */
    public int perSecond(long nowMillis) {
        while (size > 0 && nowMillis - times[head] >= WINDOW_MS) {
            head = (head + 1) % CAPACITY;
            size--;
        }
        return size;
    }

    public void clear() {
        head = 0;
        size = 0;
    }
}
