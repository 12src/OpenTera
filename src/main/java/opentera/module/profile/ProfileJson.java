package opentera.module.profile;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static net.minecraft.util.EnumChatFormatting.*;

final class ProfileJson {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().serializeNulls().create();

    private ProfileJson() {}

    static String string(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : null;
    }

    static UUID parseUuid(String text) {
        if (text == null) return null;
        try {
            return UUID.fromString(text);
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }

    static JsonElement read(Path path) throws IOException {
        return GSON.fromJson(new String(Files.readAllBytes(path), StandardCharsets.UTF_8), JsonElement.class);
    }

    static void decode(JsonArray entries, List<PlayerProfile> profiles) {
        for (JsonElement item : entries) {
            if (!item.isJsonObject()) continue;
            JsonObject object = item.getAsJsonObject();
            String player = string(object, "name");
            if (player == null) continue;
            String tabName = string(object, "tab_name");
            profiles.add(new PlayerProfile(parseUuid(string(object, "uuid")), player,
                    tabName == null ? player : tabName, string(object, "reason")));
        }
    }

    static void write(Path file, List<PlayerProfile> profiles) throws IOException {
        JsonArray entries = new JsonArray();
        for (PlayerProfile profile : profiles) {
            JsonObject object = new JsonObject();
            object.addProperty("uuid", profile.getUuid() == null ? null : profile.getUuid().toString());
            object.addProperty("name", profile.getName());
            object.addProperty("tab_name", profile.getTabName());
            object.addProperty("reason", profile.getReason());
            entries.add(object);
        }
        Files.createDirectories(file.getParent());
        Files.write(file, GSON.toJson(entries).getBytes(StandardCharsets.UTF_8));
    }
}
