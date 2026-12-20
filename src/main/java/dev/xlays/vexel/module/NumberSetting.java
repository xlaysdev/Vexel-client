package dev.xlays.vexel.module;

import java.util.Objects;

/** A decimal value kept inside [min, max]. Non-finite input is rejected. */
public final class NumberSetting implements Setting {
    private final String name;
    private final double min;
    private final double max;
    private double value;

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
