package opentera.module.profile;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.util.EnumChatFormatting;
import opentera.config.ConfigStore;
import opentera.config.ModuleConfig;
import opentera.event.EventBus;
import opentera.event.network.PacketReceiveEvent;
import opentera.game.HypixelUtils;
import opentera.game.pit.PitUtils;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.pit.Denicker;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class PlayerStats implements Module {
    private static final Logger LOGGER = LogManager.getLogger(PlayerStats.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = ConfigStore.DIRECTORY.resolve("data/stats.json");

    private final Map<UUID, PlayerRecord> records = new LinkedHashMap<>();
    private boolean loaded;
    private boolean unreadable;
    private final Denicker aliases;

    public PlayerStats() {
        this(null);
    }

    public PlayerStats(Denicker aliases) {
        this.aliases = aliases;
    }

    private void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        try {
            load();
        } catch (IOException | RuntimeException failure) {
            unreadable = true;
            LOGGER.error("Failed to load player stats {}", FILE, failure);
        }
    }

    @Override
    public String getName() {
        return "PlayerStats";
    }

    @Override
    public Category getCategory() {
        return Category.CLIENT;
    }

    @Override
    public String getDescription() {
        return "Counts your kills on and deaths to each player, shown by the stats command";
    }

    @Override
    public void init(ModuleConfig module) {
        ensureLoaded();
        EventBus.CLIENT.register(this, PacketReceiveEvent.class, this::onPacket);
    }

    private GameProfile resolve(String name) {
        NetworkPlayerInfo info = HypixelUtils.playerInfo(name);
        if (info == null) return null;
        UUID id = info.getGameProfile().getId();
        GameProfile profile = aliases != null && HypixelUtils.isSyntheticId(id) ? aliases.resolve(id) : null;
        return profile == null ? new GameProfile(id, name) : profile;
    }

    public synchronized PlayerRecord find(String name) {
        ensureLoaded();
        GameProfile profile = resolve(name);
        if (profile != null) {
            PlayerRecord record = records.get(profile.getId());
            if (record != null) return record;
        }
        for (PlayerRecord record : records.values()) {
            if (record.getName().equalsIgnoreCase(name)) return record;
        }
        return null;
    }

    public void onPacket(PacketReceiveEvent event) {
        if (!(event.getPacket() instanceof S02PacketChat)) return;
        S02PacketChat chat = (S02PacketChat) event.getPacket();
        if (chat.getType() == 2) return;
        String text = EnumChatFormatting.getTextWithoutFormattingCodes(chat.getChatComponent().getUnformattedText());
        Matcher kill = PitUtils.KILL.matcher(text);
        if (kill.find()) {
            record(kill.group("name"), true);
            return;
        }
        Matcher death = PitUtils.DEATH.matcher(text);
        if (death.find()) record(death.group("name"), false);
    }

    private synchronized void record(String name, boolean kill) {
        ensureLoaded();
        GameProfile profile = resolve(name);
        PlayerRecord record = profile == null ? find(name)
                : records.computeIfAbsent(profile.getId(), id -> new PlayerRecord(id, name, 0, 0));
        if (record == null) return;
        record.record(profile == null ? record.getName() : profile.getName(), kill);
        if (unreadable) return;
        try {
            save();
        } catch (IOException failure) {
            LOGGER.error("Failed to save player stats {}", FILE, failure);
        }
    }

    private void load() throws IOException {
        if (Files.notExists(FILE)) return;
        JsonElement root = GSON.fromJson(new String(Files.readAllBytes(FILE), StandardCharsets.UTF_8), JsonElement.class);
        if (root == null || !root.isJsonArray()) {
            unreadable = true;
            return;
        }
        for (JsonElement entry : root.getAsJsonArray()) {
            JsonObject object = entry.getAsJsonObject();
            UUID id = UUID.fromString(object.get("uuid").getAsString());
            records.put(id, new PlayerRecord(id, object.get("name").getAsString(),
                    object.get("kills").getAsInt(), object.get("deaths").getAsInt()));
        }
    }

    private void save() throws IOException {
        JsonArray entries = new JsonArray();
        for (PlayerRecord record : records.values()) {
            JsonObject object = new JsonObject();
            object.addProperty("uuid", record.getUuid().toString());
            object.addProperty("name", record.getName());
            object.addProperty("kills", record.getKills());
            object.addProperty("deaths", record.getDeaths());
            entries.add(object);
        }
        Files.createDirectories(FILE.getParent());
        Files.write(FILE, GSON.toJson(entries).getBytes(StandardCharsets.UTF_8));
    }
}
