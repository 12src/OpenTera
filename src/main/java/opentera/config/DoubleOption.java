package opentera.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleConsumer;

public class DoubleOption {
    private final String name;
    private final double preset;
    private final double min;
    private final double max;
    private final int digits;
    private final String unit;
    private final String description;
    private final List<DoubleConsumer> observers = new ArrayList<>();
    private double value;

    public DoubleOption(String name, double preset, double min, double max, int digits, String unit, String description) {
        this.name = name;
        this.preset = preset;
        this.min = min;
        this.max = max;
        this.digits = digits;
        this.unit = unit;
        this.description = description;
        this.value = preset;
    }

    public double get() {
        return value;
    }

    public void set(double requested) {
        double next = Math.max(min, Math.min(max, requested));
        if (value == next) return;
        value = next;
        observers.forEach(observer -> observer.accept(next));
    }

    public void observe(DoubleConsumer observer) {
        observers.add(observer);
    }

    public double getStep() {
        return Math.pow(10, -digits);
    }

    public String format(double value) {
        return String.format(Locale.ROOT, "%." + Math.max(0, digits) + "f", value) + unit;
    }

    public String getName() {
        return name;
    }

    public double getPreset() {
        return preset;
    }

    public double getMin() {
        return min;
    }

    public double getMax() {
        return max;
    }

    public int getDigits() {
        return digits;
    }

    public String getUnit() {
        return unit;
    }

    public String getDescription() {
        return description;
    }
}
