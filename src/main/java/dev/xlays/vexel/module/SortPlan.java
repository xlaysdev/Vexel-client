package dev.xlays.vexel.module;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Works out which slots to swap to sort a list of stack keys. A key is {@code "<item id>#<count>"};
 * {@code null} or empty means an empty slot, which always ends up last. Equal items end up next to
 * each other with the bigger stacks first.
 */
public final class SortPlan {
    private SortPlan() {
    }

    public static String key(String itemId, int count) {
        return itemId + "#" + String.format("%03d", 999 - Math.max(0, Math.min(999, count)));
    }

    private static String normalize(String key) {
        return key == null || key.isEmpty() ? "\uffff" : key;
    }

    /** Pairs {@code {i, j}} to swap, in order. Applying them leaves the list sorted. */
    public static List<int[]> swaps(List<String> keys) {
        int n = keys.size();
        String[] work = new String[n];
        for (int i = 0; i < n; i++) {
            work[i] = normalize(keys.get(i));
        }
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i < n - 1; i++) {
            int best = i;
            for (int j = i + 1; j < n; j++) {
                if (work[j].compareTo(work[best]) < 0) {
                    best = j;
                }
            }
            if (!work[best].equals(work[i])) {
                String tmp = work[i];
                work[i] = work[best];
                work[best] = tmp;
                out.add(new int[] {i, best});
            }
        }
        return out;
    }

    public static boolean isSorted(List<String> keys) {
        String[] arr = keys.stream().map(SortPlan::normalize).toArray(String[]::new);
        String[] sorted = arr.clone();
        Arrays.sort(sorted, Comparator.naturalOrder());
        return Arrays.equals(arr, sorted);
    }
}
