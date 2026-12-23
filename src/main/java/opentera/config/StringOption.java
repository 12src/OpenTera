package opentera.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public class StringOption extends Option {
    private final String preset;
    private final List<Consumer<String>> observers = new ArrayList<>();
    private String value;

    public StringOption(String name, String preset, String description) {
        super(OptionType.STRING, name, description);
        this.preset = preset;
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

    public String getPreset() {
        return preset;
    }
}
