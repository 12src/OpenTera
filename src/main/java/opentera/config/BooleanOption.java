package opentera.config;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class BooleanOption {
    private final String name;
    private final boolean preset;
    private final String description;
    private final List<Consumer<Boolean>> observers = new ArrayList<>();
    private boolean value;

    public BooleanOption(String name, boolean preset, String description) {
        this.name = name;
        this.preset = preset;
        this.description = description;
        this.value = preset;
    }

    public boolean get() {
        return value;
    }

    public void set(boolean next) {
        if (value == next) return;
        value = next;
        observers.forEach(observer -> observer.accept(next));
    }

    public void observe(Consumer<Boolean> observer) {
        observers.add(observer);
    }

    public String getName() {
        return name;
    }

    public boolean getPreset() {
        return preset;
    }

    public String getDescription() {
        return description;
    }
}
