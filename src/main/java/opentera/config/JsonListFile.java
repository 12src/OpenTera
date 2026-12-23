package opentera.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.apache.logging.log4j.LogManager;

public abstract class JsonListFile<T> {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path path;
    private final String label;
    private boolean unreadable;

    protected JsonListFile(String file, String label) {
        this.path = ConfigStore.DIRECTORY.resolve("data").resolve(file);
        this.label = label;
    }

    protected abstract T decode(JsonObject entry);

    protected abstract JsonObject encode(T entry);

    public final void load(List<T> entries) throws IOException {
        if (Files.notExists(path)) {
            unreadable = false;
            return;
        }
        // Closing an editor can trigger a save even when the original file failed to load.
        unreadable = true;
        JsonElement root;
        try {
            root = GSON.fromJson(new String(Files.readAllBytes(path), StandardCharsets.UTF_8), JsonElement.class);
        } catch (JsonParseException failure) {
            LogManager.getLogger(getClass()).warn("Ignoring unreadable " + label + " {}", path, failure);
            return;
        }
        if (root == null || !root.isJsonArray()) return;
        entries.clear();
        for (JsonElement element : root.getAsJsonArray()) {
            if (!element.isJsonObject()) continue;
            T entry = decode(element.getAsJsonObject());
            if (entry != null) entries.add(entry);
        }
        unreadable = false;
    }

    public final void save(List<T> entries) throws IOException {
        if (unreadable) throw new IOException("Refusing to overwrite unreadable " + label + " " + path);
        JsonArray array = new JsonArray();
        for (T entry : entries) array.add(encode(entry));
        Files.createDirectories(path.getParent());
        Files.write(path, GSON.toJson(array).getBytes(StandardCharsets.UTF_8));
    }
}
