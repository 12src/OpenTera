package opentera.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ConfigStore {
    private static final Logger LOGGER = LogManager.getLogger(ConfigStore.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final Path DIRECTORY = Paths.get("./config/tera");

    private String activeName = "default";

    public String getActiveName() {
        return activeName;
    }

    public void setActiveName(String name) {
        activeName = name;
    }

    public static Path pathFor(String name) {
        return DIRECTORY.resolve(name + ".json");
    }

    public static String toSnakeCase(String input) {
        return input.replaceAll("([A-Z]+)([A-Z][a-z])", "$1_$2")
                .replaceAll("([a-z\\d])([A-Z])", "$1_$2")
                .replaceAll("\\s+", "_")
                .toLowerCase(Locale.ROOT);
    }

    // Groups share one JSON object per module. Option type order decides which duplicate wins.
    private static <T> void forEach(ModuleConfig module, OptionType type,
            BiFunction<ModuleConfigGroup, String, T> lookup, Consumer<T> action) {
        for (ModuleConfigGroup group : module.getGroups()) {
            for (String name : group.getOptions(type)) {
                action.accept(lookup.apply(group, name));
            }
        }
    }

    private static JsonObject readRoot(Path path) throws IOException {
        return GSON.fromJson(new String(Files.readAllBytes(path), StandardCharsets.UTF_8), JsonObject.class);
    }

    public void save(Config config, String name) throws IOException {
        JsonObject root = new JsonObject();
        for (ModuleConfig module : config.getModules()) {
            JsonObject data = new JsonObject();
            forEach(module, OptionType.BOOLEAN, ModuleConfigGroup::getBoolean,
                    option -> data.addProperty(toSnakeCase(option.getName()), option.get()));
            forEach(module, OptionType.COLOR, ModuleConfigGroup::getColor,
                    option -> data.addProperty(toSnakeCase(option.getName()), ColorOption.toHex(option.get())));
            forEach(module, OptionType.DOUBLE, ModuleConfigGroup::getDouble,
                    option -> data.addProperty(toSnakeCase(option.getName()), option.get()));
            forEach(module, OptionType.ENUM, ModuleConfigGroup::getEnum,
                    option -> data.addProperty(toSnakeCase(option.getName()), option.get()));
            forEach(module, OptionType.INT, ModuleConfigGroup::getInt,
                    option -> data.addProperty(toSnakeCase(option.getName()), option.get()));
            forEach(module, OptionType.KEYBIND, ModuleConfigGroup::getKeybind,
                    option -> data.addProperty(toSnakeCase(option.getName()), option.getText()));
            forEach(module, OptionType.POSITION, ModuleConfigGroup::getPosition,
                    option -> data.addProperty(toSnakeCase(option.getName()), option.format()));
            forEach(module, OptionType.STRING, ModuleConfigGroup::getString,
                    option -> data.addProperty(toSnakeCase(option.getName()), option.get()));
            root.add(toSnakeCase(module.getName()), data);
        }
        Files.createDirectories(DIRECTORY);
        Files.write(pathFor(name), GSON.toJson(root).getBytes(StandardCharsets.UTF_8));
    }

    public void load(Config config, String name) throws IOException {
        Path path = pathFor(name);
        if (!Files.exists(path)) return;

        JsonObject root;
        try {
            root = readRoot(path);
        } catch (JsonParseException invalid) {
            LOGGER.warn("Ignoring unreadable config {}", path, invalid);
            return;
        }
        if (root == null) return;
        for (ModuleConfig module : config.getModules()) {
            JsonElement entry = root.get(toSnakeCase(module.getName()));
            if (entry == null) continue;
            JsonObject data = entry.getAsJsonObject();
            forEach(module, OptionType.BOOLEAN, ModuleConfigGroup::getBoolean, option -> {
                JsonElement value = get(data, option.getName());
                option.set(value == null ? option.getPreset() : value.getAsBoolean());
            });
            forEach(module, OptionType.COLOR, ModuleConfigGroup::getColor, option -> {
                JsonElement value = get(data, option.getName());
                option.set(value == null ? option.getPreset() : ColorOption.parseHex(value.getAsString(), option.getPreset()));
            });
            forEach(module, OptionType.DOUBLE, ModuleConfigGroup::getDouble, option -> {
                JsonElement value = get(data, option.getName());
                option.set(value == null ? option.getPreset() : value.getAsDouble());
            });
            forEach(module, OptionType.ENUM, ModuleConfigGroup::getEnum, option -> {
                JsonElement value = get(data, option.getName());
                int index = value == null ? -1 : value.getAsInt();
                option.set(index < 0 || index >= option.getValues().size() ? option.getPreset() : index);
            });
            forEach(module, OptionType.INT, ModuleConfigGroup::getInt, option -> {
                JsonElement value = get(data, option.getName());
                option.set(value == null ? option.getPreset() : value.getAsInt());
            });
            forEach(module, OptionType.KEYBIND, ModuleConfigGroup::getKeybind, option -> {
                JsonElement value = get(data, option.getName());
                option.parse(value == null ? null : value.getAsString());
            });
            forEach(module, OptionType.POSITION, ModuleConfigGroup::getPosition, option -> {
                JsonElement value = get(data, option.getName());
                option.parse(value == null ? null : value.getAsString());
            });
            forEach(module, OptionType.STRING, ModuleConfigGroup::getString, option -> {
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
