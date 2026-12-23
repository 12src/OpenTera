package opentera.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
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

    private static JsonObject readRoot(Path path) throws IOException {
        return GSON.fromJson(new String(Files.readAllBytes(path), StandardCharsets.UTF_8), JsonObject.class);
    }

    public void save(Config config, String name) throws IOException {
        JsonObject root = ConfigJson.encode(config);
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
        ConfigJson.apply(config, root);
    }
}
