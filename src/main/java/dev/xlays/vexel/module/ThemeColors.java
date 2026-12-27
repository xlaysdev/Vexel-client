package dev.xlays.vexel.module;

/** HUD color themes: a two-color gradient, or a moving rainbow. Colors are ARGB ints. */
public enum ThemeColors {
    VEXEL("Vexel", 0xFF55FFFF, 0xFFB46BFF),
    OCEAN("Ocean", 0xFF4DA8FF, 0xFF4DFFD2),
    SUNSET("Sunset", 0xFFFF8A4D, 0xFFFF4D9A),
    MINT("Mint", 0xFF7DFF9B, 0xFF3DD6C6),
    ROSE("Rose", 0xFFFF8FB8, 0xFFFFD1A6),
    MONO("Mono", 0xFFFFFFFF, 0xFF9A9AA4),
    RAINBOW("Rainbow", 0, 0);

    private final String label;
    private final int from;
    private final int to;

    ThemeColors(String label, int from, int to) {
        this.label = label;
        this.from = from;
        this.to = to;
    }

    public String label() {
        return label;
    }

    public static String[] labels() {
        ThemeColors[] all = values();
        String[] out = new String[all.length];
        for (int i = 0; i < all.length; i++) {
            out[i] = all[i].label;
        }
        return out;
    }

    public static ThemeColors byLabel(String label) {
        for (ThemeColors theme : values()) {
            if (theme.label.equals(label)) {
                return theme;
            }
        }
        return VEXEL;
    }

    /** Main color of the theme (start of the gradient). */
    public int accent(long timeMillis) {
        return color(0.0, timeMillis);
    }

    /**
     * Color at position {@code t} (0 to 1, clamped). Gradients go from the first color to the second
     * and back, so a long list does not end with a hard jump. The rainbow also moves with time.
     */
    public int color(double t, long timeMillis) {
        double clamped = Math.max(0.0, Math.min(1.0, t));
        if (this == RAINBOW) {
            double hue = ((timeMillis % 6000L) / 6000.0 + clamped * 0.5) % 1.0;
            return hsv(hue, 0.65, 1.0);
        }
        double wave = clamped <= 0.5 ? clamped * 2.0 : (1.0 - clamped) * 2.0;
        return lerp(from, to, wave);
    }

    public static int lerp(int a, int b, double t) {
        double f = Math.max(0.0, Math.min(1.0, t));
        int out = 0xFF000000;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int ca = (a >> shift) & 0xFF;
            int cb = (b >> shift) & 0xFF;
            out |= ((int) Math.round(ca + (cb - ca) * f) & 0xFF) << shift;
        }
        return out;
    }

    /** Same RGB with the alpha multiplied by {@code factor} (0 to 1). */
    public static int withAlpha(int argb, double factor) {
        int alpha = (int) Math.round(((argb >>> 24) & 0xFF) * Math.max(0.0, Math.min(1.0, factor)));
        return (alpha << 24) | (argb & 0x00FFFFFF);
    }

    static int hsv(double h, double s, double v) {
        double hh = (h - Math.floor(h)) * 6.0;
        int i = (int) Math.floor(hh);
        double f = hh - i;
        double p = v * (1 - s);
        double q = v * (1 - s * f);
        double u = v * (1 - s * (1 - f));
        double r;
        double g;
        double b;
        switch (i % 6) {
            case 0 -> { r = v; g = u; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = u; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = u; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return 0xFF000000 | ((int) Math.round(r * 255) << 16) | ((int) Math.round(g * 255) << 8)
                | (int) Math.round(b * 255);
    }
}
