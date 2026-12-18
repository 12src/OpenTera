package opentera.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.apache.logging.log4j.LogManager;

// Longer macro and item chords take precedence over a module's shorter binding.
public final class ExternalKeybinds {
    private final List<List<Integer>> macros;
    private final List<List<Integer>> itemBinds;

    public ExternalKeybinds(Path directory) {
        macros = read(directory.resolve("macros.json"), true);
        itemBinds = readItemBinds(directory);
    }

    public static List<List<Integer>> readItemBinds(Path directory) {
        return read(directory.resolve("item_binds.json"), false);
    }

    public Stream<List<Integer>> macros() {
        return macros.stream();
    }

    public Stream<List<Integer>> itemBinds() {
        return itemBinds.stream();
    }

    private static List<List<Integer>> read(Path path, boolean macro) {
        List<List<Integer>> bindings = new ArrayList<>();
        if (!Files.exists(path)) return bindings;
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            JsonElement root = new JsonParser().parse(reader);
            if (!root.isJsonArray()) return bindings;
            for (JsonElement entry : root.getAsJsonArray()) {
                if (!entry.isJsonObject()) continue;
                JsonObject data = entry.getAsJsonObject();
                JsonElement key = data.get("key");
                if (key == null || !key.isJsonPrimitive()) continue;
                JsonElement value = data.get(macro ? "lines" : "name");
                if (value == null || !(macro ? value.isJsonArray() : value.isJsonPrimitive())) continue;
                bindings.add(KeybindOption.parseKeys(key.getAsString()));
            }
        } catch (IOException | JsonParseException failure) {
            LogManager.getLogger(ExternalKeybinds.class).warn("Failed to read bindings from " + path, failure);
        }
        return bindings;
    }
}
