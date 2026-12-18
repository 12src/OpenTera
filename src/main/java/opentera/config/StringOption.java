package opentera.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public class StringOption {
    private final String name;
    private final String preset;
    private final String description;
    private final List<Consumer<String>> observers = new ArrayList<>();
    private String value;

    public StringOption(String name, String preset, String description) {
        this.name = name;
        this.preset = preset;
        this.description = description;
        this.value = preset;
    }

    public String get() {
        return value;
    }

    public void set(String next) {
        if (Objects.equals(value, next)) return;
        value = next;
        observers.forEach(observer -> observer.accept(next));
    }

    public void observe(Consumer<String> observer) {
        observers.add(observer);
    }

    public String getName() {
        return name;
    }

    public String getPreset() {
        return preset;
    }

    public String getDescription() {
        return description;
    }
}
