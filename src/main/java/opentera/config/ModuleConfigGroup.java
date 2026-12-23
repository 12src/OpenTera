package opentera.config;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ModuleConfigGroup {
    private final String name;
    private final Map<String, Option> options = new LinkedHashMap<>();

    public ModuleConfigGroup(String name) {
        this.name = name;
    }

    private <T extends Option> T register(T option) {
        if (options.putIfAbsent(option.getName(), option) != null) {
            throw new IllegalStateException("Option " + option.getName() + " already exists");
        }
        return option;
    }

    public BooleanOption addBoolean(String name, boolean preset, String description) {
        return register(new BooleanOption(name, preset, description));
    }

    public ButtonOption addButton(String name, String description) {
        return register(new ButtonOption(name, description));
    }

    public ColorOption addColor(String name, int preset, String description) {
        return register(new ColorOption(name, preset, description));
    }

    public DoubleOption addDouble(String name, double preset, double min, double max,
            int digits, String unit, String description) {
        return register(new DoubleOption(name, preset, min, max, digits, unit, description));
    }

    public EnumOption addEnum(String name, int preset, List<String> values, String description) {
        return register(new EnumOption(name, preset, values, description));
    }

    public IntOption addInt(String name, int preset, int min, int max, String unit, String description) {
        return register(new IntOption(name, preset, min, max, unit, description));
    }

    public KeybindOption addKeybind(String name, int preset, String description) {
        return register(new KeybindOption(name, preset, description));
    }

    public PositionOption addPosition(String name, Anchor anchor, float x, float y, String description) {
        return addPosition(name, null, null, anchor, x, y, description);
    }

    public PositionOption addPosition(String name, String reference, Anchor refAnchor, Anchor anchor,
            float x, float y, String description) {
        return register(new PositionOption(name, reference, refAnchor, anchor, x, y, description));
    }

    public StringOption addString(String name, String preset, String description) {
        return register(new StringOption(name, preset, description));
    }

    public Collection<Option> getOptions() {
        return Collections.unmodifiableCollection(options.values());
    }

    public <T extends Option> T get(String name, Class<T> type) {
        Option option = options.get(name);
        return type.isInstance(option) ? type.cast(option) : null;
    }

    public String getName() {
        return name;
    }
}
