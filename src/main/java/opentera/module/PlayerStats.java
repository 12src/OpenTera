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
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.util.EnumChatFormatting;
import opentera.config.ConfigStore;
import opentera.config.ModuleConfig;
import opentera.event.PacketReceiveEvent;
import opentera.module.pit.Denicker;
import opentera.util.HypixelUtils;
import opentera.util.ModuleUtils;
import opentera.util.PitUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class PlayerStats implements Module {
    private static final Logger LOGGER = LogManager.getLogger(PlayerStats.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = ConfigStore.DIRECTORY.resolve("data/stats.json");

    private final Map<UUID, PlayerRecord> records = new LinkedHashMap<>();
    private boolean unreadable;
    private final Denicker aliases;

    public PlayerStats() {
        this(null);
    }

    public PlayerStats(Denicker aliases) {
        this.aliases = aliases;
        try {
            load();
        } catch (IOException | JsonParseException | IllegalArgumentException | IllegalStateException failure) {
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
        ModuleUtils.events().register(this, PacketReceiveEvent.class, this::onPacket);
    }

    private GameProfile resolve(String name) {
        NetworkPlayerInfo info = HypixelUtils.playerInfo(name);
        if (info == null) return null;
        UUID id = info.getGameProfile().getId();
        GameProfile profile = aliases == null ? null : aliases.resolve(id);
        return profile == null ? new GameProfile(id, name) : profile;
    }

    public PlayerRecord find(String name) {
        GameProfile profile = resolve(name);
        if (profile != null) {
            PlayerRecord record = records.get(profile.getId());
            if (record != null) return record;
        }
        return findByName(name);
    }

    private PlayerRecord findByName(String name) {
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

    private void record(String name, boolean kill) {
        GameProfile profile = resolve(name);
        PlayerRecord record = profile == null ? findByName(name)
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

    private static JsonElement field(JsonObject object, String name) throws IOException {
        JsonElement value = object.get(name);
        if (value == null || !value.isJsonPrimitive()) throw new IOException("Invalid stats field: " + name);
        return value;
    }

    private void load() throws IOException {
        if (Files.notExists(FILE)) return;
        JsonElement root = GSON.fromJson(new String(Files.readAllBytes(FILE), StandardCharsets.UTF_8), JsonElement.class);
        if (root == null || !root.isJsonArray()) throw new IOException("Expected a list in " + FILE);
        for (JsonElement entry : root.getAsJsonArray()) {
            JsonObject object = entry.getAsJsonObject();
            UUID id = UUID.fromString(field(object, "uuid").getAsString());
            records.put(id, new PlayerRecord(id, field(object, "name").getAsString(),
                    field(object, "kills").getAsInt(), field(object, "deaths").getAsInt()));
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
