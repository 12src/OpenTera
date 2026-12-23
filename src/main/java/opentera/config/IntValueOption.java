package opentera.config;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

public abstract class IntValueOption extends Option {
    private final int preset;
    private final List<IntConsumer> observers = new ArrayList<>();
    private int value;

    IntValueOption(OptionType type, String name, int preset, String description) {
        super(type, name, description);
        this.preset = preset;
        this.value = preset;
    }

    public final int get() {
        return value;
    }

    public final int getPreset() {
        return preset;
    }

    public void set(int next) {
        if (value == next) return;
        value = next;
        observers.forEach(observer -> observer.accept(next));
    }

    public final void observe(IntConsumer observer) {
        observers.add(observer);
    }
}
