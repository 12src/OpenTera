package opentera.config;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

public class IntOption {
    private final String name;
    private final int preset;
    private final int min;
    private final int max;
    private final String unit;
    private final String description;
    private final List<IntConsumer> observers = new ArrayList<>();
    private int value;

    public IntOption(String name, int preset, int min, int max, String unit, String description) {
        this.name = name;
        this.preset = preset;
        this.min = min;
        this.max = max;
        this.unit = unit;
        this.description = description;
        this.value = preset;
    }

    public int get() {
        return value;
    }

    public void set(int requested) {
        int next = Math.max(min, Math.min(max, requested));
        if (value == next) return;
        value = next;
        observers.forEach(observer -> observer.accept(next));
    }

    public void observe(IntConsumer observer) {
        observers.add(observer);
    }

    public String format(int value) {
        return value + unit;
    }

    public String getName() {
        return name;
    }

    public int getPreset() {
        return preset;
    }

    public int getMin() {
        return min;
    }

    public int getMax() {
        return max;
    }

    public String getUnit() {
        return unit;
    }

    public String getDescription() {
        return description;
    }
}
