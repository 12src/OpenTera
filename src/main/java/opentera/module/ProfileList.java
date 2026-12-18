package opentera.module;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.authlib.GameProfile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.common.UsernameCache;
import opentera.config.BooleanOption;
import opentera.config.ConfigStore;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.ClientTickEndEvent;
import opentera.module.pit.Denicker;
import opentera.pit.PlayerProfile;
import opentera.util.HypixelUtils;
import opentera.util.MessageLevel;
import opentera.util.MessageUtils;
import opentera.util.ModuleUtils;
import opentera.util.NetworkUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import static net.minecraft.util.EnumChatFormatting.*;

public class ProfileList implements Module {
    private static final Logger LOGGER = LogManager.getLogger(ProfileList.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().serializeNulls().create();
    private static final Path LEGACY_DIR = Paths.get("./OneConfig/profiles/Default Profile");
    private static final Comparator<PlayerProfile> ORDER =
            Comparator.comparing(PlayerProfile::getName, String.CASE_INSENSITIVE_ORDER);

    private final String name;
    private final EnumChatFormatting color;
    private final String description;
    private final boolean hasAttackOption;
    private final Path file;
    private final Path roniFile;
    private final String legacyKey;
    private final List<PlayerProfile> profiles = new ArrayList<>();
    private final Map<UUID, PlayerProfile> byId = new HashMap<>();
    private final Map<String, PlayerProfile> byName = new HashMap<>();
    private final Queue<String> progress = new ConcurrentLinkedQueue<>();
    private final Queue<List<PlayerProfile>> imports = new ConcurrentLinkedQueue<>();
    private volatile boolean importing;
    private BooleanOption attack;
    private boolean loaded;
    private boolean unreadable;
    private Denicker aliases;

    public void setAliases(Denicker aliases) {
        this.aliases = aliases;
    }

    public static ProfileList enemy() {
        return new ProfileList("Enemy", RED, false, true, "roni_mod_enemy_list.json", "kosList",
                "Players marked as enemies, with no effect on KillAura");
    }

    public static ProfileList truce() {
        return new ProfileList("Truce", AQUA, true, true, "roni_mod_friend_list.json", "friendList",
                "Players KillAura and SmartTarget leave alone");
    }

    public static ProfileList watch() {
        return new ProfileList("Watch", YELLOW, false, false, null, null,
                "Players marked until the game closes, with no effect on KillAura");
    }

    public ProfileList(String name, EnumChatFormatting color, boolean hasAttackOption, boolean persistent,
                       String roniName, String legacyKey, String description) {
        this.name = name;
        this.color = color;
        this.hasAttackOption = hasAttackOption;
        this.description = description;
        file = persistent ? ConfigStore.DIRECTORY.resolve("data/" + name.toLowerCase(Locale.ROOT) + ".json") : null;
        roniFile = roniName == null ? null : Paths.get("./roni-mod").resolve(roniName);
        this.legacyKey = legacyKey;
    }

    // Standalone commands can access the list without module initialization.
    private void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        try {
            load();
        } catch (JsonParseException failure) {
            unreadable = true;
            LOGGER.warn("Ignoring unreadable {} list {}", name, file, failure);
        } catch (IOException failure) {
            unreadable = true;
            LOGGER.error("Failed to load the {} list", name, failure);
        }
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public Category getCategory() {
        return Category.CLIENT;
    }

    @Override
    public String getDescription() {
        return description;
    }

    public EnumChatFormatting getColor() {
        return color;
    }

    public String getMarker() {
        return color.toString() + BOLD + Character.toUpperCase(name.charAt(0));
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        if (hasAttackOption) {
            attack = general.addBoolean("Attack", false, "Whether KillAura and SmartTarget may still hit a listed player");
        }
        if (roniFile != null) {
            ModuleConfigGroup group = config.getOrCreateGroup("Import");
            group.addButton("Import from Roni Mod", "Adds everyone in " + roniFile
                    + ", looking each name up from the UUID it stores").observe(this::importRoni);
            group.addButton("Import from Old Tera Mod", "Adds everyone in the old Tera mod's "
                    + legacyKey + " under " + LEGACY_DIR).observe(this::importLegacy);
        }
        ensureLoaded();
        ModuleUtils.events().register(this, ClientTickEndEvent.class, this::onTick);
    }

    public List<PlayerProfile> getProfiles() {
        ensureLoaded();
        return Collections.unmodifiableList(profiles);
    }

    public PlayerProfile find(String player) {
        ensureLoaded();
        return byName.get(player.toLowerCase(Locale.ROOT));
    }

    public PlayerProfile find(UUID id) {
        ensureLoaded();
        PlayerProfile entry = byId.get(id);
        if (entry != null) return entry;
        if (aliases != null && HypixelUtils.isSyntheticId(id)) {
            String name = aliases.aliasName(id);
            if (name != null) return find(name);
        }
        NetworkPlayerInfo info = HypixelUtils.playerInfo(id);
        if (info == null) return null;
        PlayerProfile pending = find(info.getGameProfile().getName());
        return pending != null && pending.getUuid() == null ? pending : null;
    }

    public boolean contains(UUID id) {
        return find(id) != null;
    }

    public boolean preventsAttack(UUID id) {
        return attack != null && !attack.get() && contains(id);
    }

    public void add(PlayerProfile profile) {
        ensureLoaded();
        profiles.add(profile);
        reindex();
    }

    public void remove(PlayerProfile profile) {
        ensureLoaded();
        profiles.remove(profile);
        reindex();
    }

    public void clear() {
        ensureLoaded();
        profiles.clear();
        reindex();
    }

    private void reindex() {
        profiles.sort(ORDER);
        byId.clear();
        byName.clear();
        for (PlayerProfile profile : profiles) {
            if (profile.getUuid() != null) byId.putIfAbsent(profile.getUuid(), profile);
            byName.putIfAbsent(profile.getName().toLowerCase(Locale.ROOT), profile);
        }
    }

    private static String string(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : null;
    }

    private static UUID parseUuid(String text) {
        if (text == null) return null;
        try {
            return UUID.fromString(text);
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }

    private static JsonElement read(Path path) throws IOException {
        return GSON.fromJson(new String(Files.readAllBytes(path), StandardCharsets.UTF_8), JsonElement.class);
    }

    private void load() throws IOException {
        if (file == null || Files.notExists(file)) return;
        JsonElement root = read(file);
        if (root == null || !root.isJsonArray()) {
            unreadable = true;
            return;
        }
        for (JsonElement item : root.getAsJsonArray()) {
            if (!item.isJsonObject()) continue;
            JsonObject object = item.getAsJsonObject();
            String player = string(object, "name");
            if (player == null) continue;
            String tabName = string(object, "tab_name");
            profiles.add(new PlayerProfile(parseUuid(string(object, "uuid")), player,
                    tabName == null ? player : tabName, string(object, "reason")));
        }
        reindex();
    }

    public void save() throws IOException {
        if (file == null) return;
        ensureLoaded();
        if (unreadable) throw new IOException("Refusing to overwrite unreadable list " + file);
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

    private void saveChanges() {
        reindex();
        try {
            save();
        } catch (IOException failure) {
            LOGGER.error("Failed to save the {} list", name, failure);
        }
    }

    private void merge(List<PlayerProfile> incoming) {
        Set<String> names = new HashSet<>(byName.keySet());
        int before = profiles.size();
        for (PlayerProfile profile : incoming) {
            if (names.add(profile.getName().toLowerCase(Locale.ROOT))) profiles.add(profile);
        }
        int added = profiles.size() - before;
        if (added > 0) saveChanges();
        MessageUtils.send(MessageLevel.INFO, "Imported " + YELLOW + added + RESET
                + " players into the " + YELLOW + name + RESET + " list");
    }

    private void importLegacy() {
        Path file = LEGACY_DIR.resolve("pitutils/pitutils.json");
        if (!Files.exists(file)) file = LEGACY_DIR.resolve("pitutils.json");
        JsonElement root;
        try {
            root = read(file);
        } catch (IOException | JsonParseException failure) {
            MessageUtils.send(MessageLevel.ERROR, "Failed to read the old Tera mod's config under " + YELLOW + LEGACY_DIR);
            LOGGER.error("Failed to read the old Tera mod's config under {}", LEGACY_DIR, failure);
            return;
        }
        JsonElement players = root != null && root.isJsonObject() ? root.getAsJsonObject().get(legacyKey) : null;
        List<PlayerProfile> incoming = new ArrayList<>();
        if (players != null && players.isJsonArray()) {
            for (JsonElement player : players.getAsJsonArray()) {
                if (player.isJsonPrimitive()) incoming.add(HypixelUtils.profile(player.getAsString()));
            }
        }
        merge(incoming);
    }

    private Map<UUID, String> readRoni() throws IOException {
        JsonElement root = read(roniFile);
        Map<UUID, String> players = new LinkedHashMap<>();
        if (root == null || !root.isJsonObject()) return players;
        for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject().entrySet()) {
            UUID id = parseUuid(entry.getKey());
            if (id == null || byId.containsKey(id)) continue;
            JsonElement reason = entry.getValue();
            players.put(id, reason.isJsonPrimitive() ? reason.getAsString() : "");
        }
        return players;
    }

    private void importRoni() {
        if (importing) {
            MessageUtils.send(MessageLevel.ERROR, "An import into the " + YELLOW + name + RESET
                    + " list is already running");
            return;
        }
        Map<UUID, String> players;
        try {
            players = readRoni();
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
                return root != null && root.isJsonObject() ? string(root.getAsJsonObject(), "name") : null;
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

    private static PlayerProfile refresh(PlayerProfile entry) {
        NetworkPlayerInfo info = entry.getUuid() == null
                ? HypixelUtils.playerInfo(entry.getName()) : HypixelUtils.playerInfo(entry.getUuid());
        if (info == null) return null;
        GameProfile player = info.getGameProfile();
        if (HypixelUtils.isSyntheticId(player.getId())) return null;
        String tabName = HypixelUtils.isInPit() ? HypixelUtils.tabName(info) : entry.getTabName();
        return new PlayerProfile(player.getId(), player.getName(), tabName, entry.getReason());
    }

    public void onTick(ClientTickEndEvent event) {
        ensureLoaded();
        String message;
        while ((message = progress.poll()) != null) MessageUtils.send(MessageLevel.INFO, message);
        List<PlayerProfile> incoming;
        while ((incoming = imports.poll()) != null) merge(incoming);
        if (Minecraft.getMinecraft().getNetHandler() == null) return;

        boolean changed = false;
        for (int i = 0; i < profiles.size(); i++) {
            PlayerProfile entry = profiles.get(i);
            PlayerProfile updated = refresh(entry);
            if (updated != null && !updated.equals(entry)) {
                profiles.set(i, updated);
                changed = true;
            }
        }
        if (changed) saveChanges();
    }
}
