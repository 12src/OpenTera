package opentera.config;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ModuleConfigGroup {
    private final String name;
    private final Map<String, OptionType> types = new LinkedHashMap<>();
    private final Map<String, BooleanOption> booleanOptions = new HashMap<>();
    private final Map<String, ButtonOption> buttonOptions = new HashMap<>();
    private final Map<String, ColorOption> colorOptions = new HashMap<>();
    private final Map<String, DoubleOption> doubleOptions = new HashMap<>();
    private final Map<String, EnumOption> enumOptions = new HashMap<>();
    private final Map<String, IntOption> intOptions = new HashMap<>();
    private final Map<String, KeybindOption> keybindOptions = new HashMap<>();
    private final Map<String, PositionOption> positionOptions = new HashMap<>();
    private final Map<String, StringOption> stringOptions = new HashMap<>();

    public ModuleConfigGroup(String name) {
        this.name = name;
    }

    private <T> T register(String name, OptionType type, Map<String, T> options, T option) {
        if (types.containsKey(name)) {
            throw new IllegalStateException("Option " + name + " already exists");
        }
        types.put(name, type);
        options.put(name, option);
        return option;
    }

    public BooleanOption addBoolean(String name, boolean preset, String description) {
        return register(name, OptionType.BOOLEAN, booleanOptions,
                new BooleanOption(name, preset, description));
    }

    public ButtonOption addButton(String name, String description) {
        return register(name, OptionType.BUTTON, buttonOptions,
                new ButtonOption(name, description));
    }

    public ColorOption addColor(String name, int preset, String description) {
        return register(name, OptionType.COLOR, colorOptions,
                new ColorOption(name, preset, description));
    }

    public DoubleOption addDouble(String name, double preset, double min, double max,
            int digits, String unit, String description) {
        return register(name, OptionType.DOUBLE, doubleOptions,
                new DoubleOption(name, preset, min, max, digits, unit, description));
    }

    public EnumOption addEnum(String name, int preset, List<String> values, String description) {
        return register(name, OptionType.ENUM, enumOptions,
                new EnumOption(name, preset, values, description));
    }

    public IntOption addInt(String name, int preset, int min, int max, String unit, String description) {
        return register(name, OptionType.INT, intOptions,
                new IntOption(name, preset, min, max, unit, description));
    }

    public KeybindOption addKeybind(String name, int preset, String description) {
        return register(name, OptionType.KEYBIND, keybindOptions,
                new KeybindOption(name, preset, description));
    }

    public PositionOption addPosition(String name, Anchor anchor, float x, float y, String description) {
        return addPosition(name, null, null, anchor, x, y, description);
    }

    public PositionOption addPosition(String name, String reference, Anchor refAnchor, Anchor anchor,
            float x, float y, String description) {
        return register(name, OptionType.POSITION, positionOptions,
                new PositionOption(name, reference, refAnchor, anchor, x, y, description));
    }

    public StringOption addString(String name, String preset, String description) {
        return register(name, OptionType.STRING, stringOptions,
                new StringOption(name, preset, description));
    }

    public BooleanOption getBoolean(String name) {
        return booleanOptions.get(name);
    }

    public ButtonOption getButton(String name) {
        return buttonOptions.get(name);
    }

    public ColorOption getColor(String name) {
        return colorOptions.get(name);
    }

    public DoubleOption getDouble(String name) {
        return doubleOptions.get(name);
    }

    public EnumOption getEnum(String name) {
        return enumOptions.get(name);
    }

    public IntOption getInt(String name) {
        return intOptions.get(name);
    }

    public KeybindOption getKeybind(String name) {
        return keybindOptions.get(name);
    }

    public PositionOption getPosition(String name) {
        return positionOptions.get(name);
    }

    public StringOption getString(String name) {
        return stringOptions.get(name);
    }

    public Map<String, OptionType> getTypes() {
        return Collections.unmodifiableMap(types);
    }

    public List<String> getOptions(OptionType type) {
        return types.entrySet().stream()
                .filter(entry -> entry.getValue().equals(type))
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    public String getName() {
        return name;
    }
}
