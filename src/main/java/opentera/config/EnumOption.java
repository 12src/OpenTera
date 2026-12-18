package opentera.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.IntConsumer;

public class EnumOption {
    private final String name;
    private final int preset;
    private final List<String> values;
    private final String description;
    private final List<IntConsumer> observers = new ArrayList<>();
    private int value;

    public EnumOption(String name, int preset, List<String> values, String description) {
        this.name = name;
        this.preset = preset;
        this.values = Collections.unmodifiableList(new ArrayList<>(values));
        this.description = description;
        this.value = preset;
    }

    public int get() {
        return value;
    }

    public void set(int next) {
        if (value == next) return;
        value = next;
        observers.forEach(observer -> observer.accept(next));
    }

    public void observe(IntConsumer observer) {
        observers.add(observer);
    }

    public String getSelected() {
        return values.get(value);
    }

    public String getName() {
        return name;
    }

    public int getPreset() {
        return preset;
    }

    public List<String> getValues() {
        return values;
    }

    public String getDescription() {
        return description;
    }
}
