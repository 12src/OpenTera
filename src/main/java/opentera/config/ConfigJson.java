package opentera.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.function.Consumer;

import static opentera.config.ConfigStore.toSnakeCase;

final class ConfigJson {
    private ConfigJson() {}

    // Groups share one JSON object per module. Option type order decides which duplicate wins.
    private static <T extends Option> void forEach(ModuleConfig module, Class<T> type, Consumer<T> action) {
        for (ModuleConfigGroup group : module.getGroups()) {
            for (Option option : group.getOptions()) {
                if (type.isInstance(option)) action.accept(type.cast(option));
            }
        }
    }

    static JsonObject encode(Config config) {
        JsonObject root = new JsonObject();
        for (ModuleConfig module : config.getModules()) {
            JsonObject data = new JsonObject();
            forEach(module, BooleanOption.class,
                    option -> data.addProperty(toSnakeCase(option.getName()), option.get()));
            forEach(module, ColorOption.class,
                    option -> data.addProperty(toSnakeCase(option.getName()), ColorOption.toHex(option.get())));
            forEach(module, DoubleOption.class,
                    option -> data.addProperty(toSnakeCase(option.getName()), option.get()));
            forEach(module, EnumOption.class,
                    option -> data.addProperty(toSnakeCase(option.getName()), option.get()));
            forEach(module, IntOption.class,
                    option -> data.addProperty(toSnakeCase(option.getName()), option.get()));
            forEach(module, KeybindOption.class,
                    option -> data.addProperty(toSnakeCase(option.getName()), option.getText()));
            forEach(module, PositionOption.class,
                    option -> data.addProperty(toSnakeCase(option.getName()), option.format()));
            forEach(module, StringOption.class,
                    option -> data.addProperty(toSnakeCase(option.getName()), option.get()));
            root.add(toSnakeCase(module.getName()), data);
        }
        return root;
    }

    static void apply(Config config, JsonObject root) {
        for (ModuleConfig module : config.getModules()) {
            JsonElement entry = root.get(toSnakeCase(module.getName()));
            if (entry == null) continue;
            JsonObject data = entry.getAsJsonObject();
            forEach(module, BooleanOption.class, option -> {
                JsonElement value = get(data, option.getName());
                option.set(value == null ? option.getPreset() : value.getAsBoolean());
            });
            forEach(module, ColorOption.class, option -> {
                JsonElement value = get(data, option.getName());
                option.set(value == null ? option.getPreset() : ColorOption.parseHex(value.getAsString(), option.getPreset()));
            });
            forEach(module, DoubleOption.class, option -> {
                JsonElement value = get(data, option.getName());
                option.set(value == null ? option.getPreset() : value.getAsDouble());
            });
            forEach(module, EnumOption.class, option -> {
                JsonElement value = get(data, option.getName());
                int index = value == null ? -1 : value.getAsInt();
                option.set(index < 0 || index >= option.getValues().size() ? option.getPreset() : index);
            });
            forEach(module, IntOption.class, option -> {
                JsonElement value = get(data, option.getName());
                option.set(value == null ? option.getPreset() : value.getAsInt());
            });
            forEach(module, KeybindOption.class, option -> {
                JsonElement value = get(data, option.getName());
                option.parse(value == null ? null : value.getAsString());
            });
            forEach(module, PositionOption.class, option -> {
                JsonElement value = get(data, option.getName());
                option.parse(value == null ? null : value.getAsString());
            });
            forEach(module, StringOption.class, option -> {
                JsonElement value = get(data, option.getName());
                option.set(value == null ? option.getPreset() : value.getAsString());
            });
        }
    }

    private static JsonElement get(JsonObject data, String name) {
        JsonElement value = data.get(toSnakeCase(name));
        return value == null || value.isJsonNull() ? null : value;
    }
}
