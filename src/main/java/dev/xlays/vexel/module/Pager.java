package dev.xlays.vexel.module;

/** Page arithmetic for the menu. Pages are zero-based. */
public final class Pager {
    private Pager() {
    }

    /** How many items fit on a page: whole rows that fit in the height, times the column count (at least one). */
    public static int perPage(int availableHeight, int rowHeight, int columns) {
        if (rowHeight <= 0 || columns <= 0) {
            return 1;
        }
        return Math.max(1, availableHeight / rowHeight) * columns;
    }

    /** Number of pages for a list; an empty list still has one (empty) page. */
    public static int pageCount(int total, int perPage) {
        if (perPage <= 0 || total <= 0) {
            return 1;
        }
        return (total + perPage - 1) / perPage;
    }

    /** Keeps a page number inside [0, pageCount - 1]. */
    public static int clamp(int page, int total, int perPage) {
        return Math.max(0, Math.min(page, pageCount(total, perPage) - 1));
    }

    /** Index of the first item on the page. */
    public static int start(int page, int perPage) {
        return Math.max(0, page) * Math.max(1, perPage);
    }

    /** Index one past the last item on the page. */
    public static int end(int page, int perPage, int total) {
        return Math.min(Math.max(0, total), start(page, perPage) + Math.max(1, perPage));
    }
}
