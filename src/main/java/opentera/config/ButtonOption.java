package opentera.config;

import java.util.ArrayList;
import java.util.List;

public class ButtonOption {
    private final String name;
    private final String description;
    private final List<Runnable> observers = new ArrayList<>();

    public ButtonOption(String name, String description) {
        this.name = name;
        this.description = description;
    }

    public void click() {
        observers.forEach(Runnable::run);
    }

    public void observe(Runnable observer) {
        observers.add(observer);
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }
}
