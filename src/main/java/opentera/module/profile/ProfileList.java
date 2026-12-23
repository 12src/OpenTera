package opentera.module.profile;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.mojang.authlib.GameProfile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.util.EnumChatFormatting;
import opentera.config.BooleanOption;
import opentera.config.ConfigStore;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickEndEvent;
import opentera.game.HypixelUtils;
import opentera.game.chat.MessageLevel;
import opentera.game.chat.MessageUtils;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.pit.Denicker;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import static net.minecraft.util.EnumChatFormatting.*;

public class ProfileList implements Module {
    private static final Logger LOGGER = LogManager.getLogger(ProfileList.class);
    private static final Comparator<PlayerProfile> ORDER =
            Comparator.comparing(PlayerProfile::getName, String.CASE_INSENSITIVE_ORDER);

    private final String name;
    private final EnumChatFormatting color;
    private final String description;
    private final boolean hasAttackOption;
    private final Path file;
    private final ProfileImporter importer;
    private final List<PlayerProfile> profiles = new ArrayList<>();
    private final Map<UUID, PlayerProfile> byId = new HashMap<>();
    private final Map<String, PlayerProfile> byName = new HashMap<>();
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
        importer = roniName == null ? null : new ProfileImporter(name, roniName, legacyKey);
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
        if (importer != null) importer.register(config, byId.keySet(), this::merge);
        ensureLoaded();
        EventBus.CLIENT.register(this, ClientTickEndEvent.class, this::onTick);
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

    private void load() throws IOException {
        if (file == null || Files.notExists(file)) return;
        JsonElement root = ProfileJson.read(file);
        if (root == null || !root.isJsonArray()) {
            unreadable = true;
            return;
        }
        ProfileJson.decode(root.getAsJsonArray(), profiles);
        reindex();
    }

    public void save() throws IOException {
        if (file == null) return;
        ensureLoaded();
        if (unreadable) throw new IOException("Refusing to overwrite unreadable list " + file);
        ProfileJson.write(file, profiles);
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
        if (importer != null) importer.drain(this::merge);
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
