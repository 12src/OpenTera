package opentera.config;

import java.util.ArrayList;
import java.util.List;

public class ButtonOption extends Option {
    private final List<Runnable> observers = new ArrayList<>();

    public ButtonOption(String name, String description) {
        super(OptionType.BUTTON, name, description);
    }

    public void click() {
        observers.forEach(Runnable::run);
    }

    public void observe(Runnable observer) {
        observers.add(observer);
    }
}
