package opentera.module.profile;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;
import net.minecraftforge.common.UsernameCache;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.game.chat.MessageLevel;
import opentera.game.chat.MessageUtils;
import opentera.net.NetworkUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import static net.minecraft.util.EnumChatFormatting.*;

final class ProfileImporter {
    private static final Logger LOGGER = LogManager.getLogger(ProfileImporter.class);
    private static final Gson GSON = new Gson();
    private static final Path LEGACY_DIR = Paths.get("./OneConfig/profiles/Default Profile");

    private final String name;
    private final Path roniFile;
    private final String legacyKey;
    private final Queue<String> progress = new ConcurrentLinkedQueue<>();
    private final Queue<List<PlayerProfile>> imports = new ConcurrentLinkedQueue<>();
    private volatile boolean importing;

    ProfileImporter(String name, String roniName, String legacyKey) {
        this.name = name;
        roniFile = Paths.get("./roni-mod").resolve(roniName);
        this.legacyKey = legacyKey;
    }

    void register(ModuleConfig config, Set<UUID> known, Consumer<List<PlayerProfile>> merge) {
        ModuleConfigGroup group = config.getOrCreateGroup("Import");
        group.addButton("Import from Roni Mod", "Adds everyone in " + roniFile
                + ", looking each name up from the UUID it stores").observe(() -> importRoni(known));
        group.addButton("Import from Old Tera Mod", "Adds everyone in the old Tera mod's "
                + legacyKey + " under " + LEGACY_DIR).observe(() -> importLegacy(merge));
    }

    void drain(Consumer<List<PlayerProfile>> merge) {
        String message;
        while ((message = progress.poll()) != null) MessageUtils.send(MessageLevel.INFO, message);
        List<PlayerProfile> incoming;
        while ((incoming = imports.poll()) != null) merge.accept(incoming);
    }

    private void importLegacy(Consumer<List<PlayerProfile>> merge) {
        Path file = LEGACY_DIR.resolve("pitutils/pitutils.json");
        if (!Files.exists(file)) file = LEGACY_DIR.resolve("pitutils.json");
        JsonElement root;
        try {
            root = ProfileJson.read(file);
        } catch (IOException | JsonParseException failure) {
            MessageUtils.send(MessageLevel.ERROR, "Failed to read the old Tera mod's config under " + YELLOW + LEGACY_DIR);
            LOGGER.error("Failed to read the old Tera mod's config under {}", LEGACY_DIR, failure);
            return;
        }
        JsonElement players = root != null && root.isJsonObject() ? root.getAsJsonObject().get(legacyKey) : null;
        List<PlayerProfile> incoming = new ArrayList<>();
        if (players != null && players.isJsonArray()) {
            for (JsonElement player : players.getAsJsonArray()) {
                if (player.isJsonPrimitive()) incoming.add(PlayerProfile.lookup(player.getAsString()));
            }
        }
        merge.accept(incoming);
    }

    private Map<UUID, String> readRoni(Set<UUID> known) throws IOException {
        JsonElement root = ProfileJson.read(roniFile);
        Map<UUID, String> players = new LinkedHashMap<>();
        if (root == null || !root.isJsonObject()) return players;
        for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject().entrySet()) {
            UUID id = ProfileJson.parseUuid(entry.getKey());
            if (id == null || known.contains(id)) continue;
            JsonElement reason = entry.getValue();
            players.put(id, reason.isJsonPrimitive() ? reason.getAsString() : "");
        }
        return players;
    }

    private void importRoni(Set<UUID> known) {
        if (importing) {
            MessageUtils.send(MessageLevel.ERROR, "An import into the " + YELLOW + name + RESET
                    + " list is already running");
            return;
        }
        Map<UUID, String> players;
        try {
            players = readRoni(known);
        } catch (IOException | JsonParseException failure) {
            MessageUtils.send(MessageLevel.ERROR, "Failed to read " + YELLOW + roniFile);
            LOGGER.error("Failed to read the Roni Mod list {}", roniFile, failure);
            return;
        }
        if (players.isEmpty()) {
            MessageUtils.send(MessageLevel.INFO, "The " + YELLOW + name + RESET
                    + " list already has everyone in Roni Mod's list");
            return;
        }
        MessageUtils.send(MessageLevel.INFO, "Looking up " + YELLOW + players.size() + RESET
                + " names for the " + YELLOW + name + RESET + " list");
        importing = true;
        Thread worker = new Thread(() -> resolveNames(players), "tera-profile-import");
        worker.setDaemon(true);
        worker.start();
    }

    private static String lookupName(UUID id) {
        String cached = UsernameCache.getLastKnownUsername(id);
        if (cached != null) return cached;
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                Thread.sleep(attempt == 1 ? 1000L : 5000L * attempt);
                String response = NetworkUtils.get("https://api.mojang.com/user/profile/" + id);
                JsonElement root = GSON.fromJson(response, JsonElement.class);
                return root != null && root.isJsonObject() ? ProfileJson.string(root.getAsJsonObject(), "name") : null;
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return null;
            } catch (IOException | JsonParseException failure) {
                if (attempt == 3) LOGGER.warn("Failed to look up the name of {}", id, failure);
            }
        }
        return null;
    }

    private static String duration(long millis) {
        long seconds = millis / 1000;
        return seconds < 60 ? seconds + "s" : seconds / 60 + "m " + seconds % 60 + "s";
    }

    private void resolveNames(Map<UUID, String> players) {
        List<PlayerProfile> incoming = new ArrayList<>();
        long start = System.currentTimeMillis();
        long last = start;
        int total = players.size();
        int done = 0;
        for (Map.Entry<UUID, String> entry : players.entrySet()) {
            String player = lookupName(entry.getKey());
            if (player != null) {
                String reason = entry.getValue();
                incoming.add(new PlayerProfile(entry.getKey(), player, player, reason.isEmpty() ? null : reason));
            }
            done++;
            long now = System.currentTimeMillis();
            if (now - last < 3000) continue;
            last = now;
            long remaining = (now - start) * (total - done) / done;
            progress.add("Importing into the " + YELLOW + name + RESET + " list: " + YELLOW + done + "/" + total
                    + GRAY + " (" + done * 100 / total + "%)" + RESET + ", about " + YELLOW
                    + duration(remaining) + RESET + " left");
        }
        imports.add(incoming);
        importing = false;
    }
}
