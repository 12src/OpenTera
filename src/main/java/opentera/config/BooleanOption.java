package opentera.config;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class BooleanOption extends Option {
    private final boolean preset;
    private final List<Consumer<Boolean>> observers = new ArrayList<>();
    private boolean value;

    public BooleanOption(String name, boolean preset, String description) {
        super(OptionType.BOOLEAN, name, description);
        this.preset = preset;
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

    public boolean getPreset() {
        return preset;
    }
}
