package dev.xlays.vexel.module;

import java.util.Objects;

/** A decimal value kept inside [min, max]. Non-finite input is rejected. */
public final class NumberSetting implements Setting {
    private final String name;
    private final double min;
    private final double max;
    private double value;
    private boolean hidden;

    public NumberSetting(String name, double defaultValue, double min, double max) {
        this.name = Objects.requireNonNull(name, "name");
        if (!Double.isFinite(min) || !Double.isFinite(max) || min > max) {
            throw new IllegalArgumentException("invalid range [" + min + ", " + max + "]");
        }
        if (!Double.isFinite(defaultValue)) {
            throw new IllegalArgumentException("default must be finite");
        }
        this.min = min;
        this.max = max;
        this.value = clamp(defaultValue);
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public boolean hidden() {
        return hidden;
    }

    /** Keeps the value saved but out of the menu. Returns this for chaining. */
    public NumberSetting hide() {
        hidden = true;
        return this;
    }

    public double min() {
        return min;
    }

    public double max() {
        return max;
    }

    public double get() {
        return value;
    }

    public int getInt() {
        return (int) Math.round(value);
    }

    /** Sets the value, clamped to the range. Returns false and keeps the old value if not finite. */
    public boolean set(double newValue) {
        if (!Double.isFinite(newValue)) {
            return false;
        }
        value = clamp(newValue);
        return true;
    }

    /** Position of the value inside its range, 0 to 1. Used by sliders. */
    public double fraction() {
        return max == min ? 0.0 : (value - min) / (max - min);
    }

    /** Sets the value from a slider position; non-finite input is ignored. */
    public void setFraction(double fraction) {
        if (Double.isFinite(fraction)) {
            set(min + Math.max(0.0, Math.min(1.0, fraction)) * (max - min));
        }
    }

    /** Short text for the menu: whole numbers for wide ranges, two decimals otherwise. */
    public String display() {
        return String.format(java.util.Locale.ROOT, (max - min) >= 20 ? "%.0f" : "%.2f", value);
    }

    private double clamp(double v) {
        return Math.max(min, Math.min(max, v));
    }

    @Override
    public String serialize() {
        return Double.toString(value);
    }

    @Override
    public void load(String raw) {
        if (raw == null) {
            return;
        }
        try {
            set(Double.parseDouble(raw.trim()));
        } catch (NumberFormatException ignored) {
            // keep the current value
        }
    }
}
