package opentera.module.pit;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import com.mojang.util.UUIDTypeAdapter;
import java.io.IOException;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.network.play.server.S01PacketJoinGame;
import net.minecraft.network.play.server.S07PacketRespawn;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickEndEvent;
import opentera.event.gui.TabListEvent;
import opentera.event.gui.TabNameEvent;
import opentera.event.network.PacketReceiveEvent;
import opentera.event.player.DisplayNameEvent;
import opentera.game.HypixelUtils;
import opentera.game.chat.MessageLevel;
import opentera.game.chat.MessageUtils;
import opentera.game.pit.PitMysticItem;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.net.NetworkUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class Denicker implements Module {
    private static final Logger LOGGER = LogManager.getLogger(Denicker.class);
    private final Minecraft mc = Minecraft.getMinecraft();
    private static final Pattern OWNER = Pattern.compile("^(\\[[IVXL-]*?\\d+?] )(?:\\[([\\w+]+)] )?(\\w+)$");
    private static final Gson GSON = new Gson();
    private static final int[] SLOTS = {1, 4, 3, 0, 2};
    private final Map<UUID, String> names = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> profileIds = new ConcurrentHashMap<>();
    private final Set<UUID> checking = ConcurrentHashMap.newKeySet();
    private final Set<UUID> triedProfiles = ConcurrentHashMap.newKeySet();
    private final Set<Integer> triedItems = ConcurrentHashMap.newKeySet();
    private final Queue<AliasNotice> notices = new ConcurrentLinkedQueue<>();
    private BooleanOption itemLookup;

    @Override
    public String getName() {
        return "Denicker";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Looks up the account behind a nicked player; hold sneak to read the real name";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        itemLookup = general.addBoolean("Item Lookup", true,
                "Whether to ask pitpal.rocks who owns a mystic item when the tab list does not leak the account");
        ModuleToggle.register(config, true, 0, this::enable, this::disable);
    }

    private void enable() {
        EventBus.CLIENT.register(this, ClientTickEndEvent.class, this::update);
        EventBus.CLIENT.register(this, DisplayNameEvent.class, this::display);
        EventBus.CLIENT.register(this, PacketReceiveEvent.class, this::receive);
        EventBus.CLIENT.register(this, TabListEvent.class,
                event -> event.setEntries(HypixelUtils.filterDuplicates(event.getEntries())));
        EventBus.CLIENT.register(this, TabNameEvent.class, this::tab);
    }

    private void disable() {
        EventBus.CLIENT.unregister(this);
    }

    public GameProfile resolve(UUID alias) {
        UUID id = profileIds.get(alias);
        String name = aliasName(alias);
        return name == null || id == null ? null : new GameProfile(id, name);
    }

    public String aliasName(UUID alias) {
        return names.get(alias);
    }

    private void receive(PacketReceiveEvent event) {
        if (event.getPacket() instanceof S01PacketJoinGame || event.getPacket() instanceof S07PacketRespawn) {
            names.clear();
            profileIds.clear();
            triedProfiles.clear();
        }
    }

    private PitMysticItem candidate(EntityOtherPlayerMP player) {
        for (int slot : SLOTS) {
            PitMysticItem item = PitMysticItem.fromItemStack(player.getEquipmentInSlot(slot));
            if (item == null || Math.abs(item.getNonce()) < 10 || triedItems.contains(item.getNonce())) continue;
            if (item.getEnchantments().stream().noneMatch(enchantment -> enchantment.getType().isRare())) return item;
        }
        return null;
    }

    private static String owner(int nonce) throws IOException {
        JsonElement response = GSON.fromJson(NetworkUtils.get("https://pitpal.rocks/api/listings/items/nonce" + nonce),
                JsonElement.class);
        if (response == null || !response.isJsonObject()) return null;
        JsonObject result = response.getAsJsonObject();
        if (!result.has("sucess") || !result.get("sucess").getAsBoolean()) {
            throw new IOException("pitpal.rocks refused the request for nonce " + nonce);
        }
        JsonArray data = result.getAsJsonArray("data");
        if (data == null || data.size() == 0) return null;
        JsonElement owner = data.get(0).getAsJsonObject().get("ownerusername");
        if (owner == null || !owner.isJsonPrimitive()) return null;
        Matcher match = OWNER.matcher(EnumChatFormatting.getTextWithoutFormattingCodes(owner.getAsString()));
        if (!match.find()) return null;
        String rank = match.group(2);
        return "MVP++".equals(rank) || "YOUTUBER".equals(rank) ? match.group(3) : null;
    }

    private static UUID lookupId(String name) {
        try {
            JsonElement profile = GSON.fromJson(NetworkUtils.get("https://api.mojang.com/users/profiles/minecraft/" + name),
                    JsonElement.class);
            if (profile == null || !profile.isJsonObject() || !profile.getAsJsonObject().has("id")) return null;
            return UUIDTypeAdapter.fromString(profile.getAsJsonObject().get("id").getAsString());
        } catch (IOException | RuntimeException failure) {
            LOGGER.warn("Failed to look up the UUID of {}", name, failure);
            return null;
        }
    }

    private UUID candidateId(EntityOtherPlayerMP player) {
        String tab = HypixelUtils.tabName(player.getName());
        for (NetworkPlayerInfo entry : HypixelUtils.tabEntries()) {
            UUID id = entry.getGameProfile().getId();
            if (id.equals(player.getUniqueID()) || HypixelUtils.isSyntheticId(id)) continue;
            if (tab.equals(HypixelUtils.tabName(entry))) return id;
        }
        return null;
    }

    private void lookupProfile(UUID alias, UUID candidate, String nick) {
        try {
            GameProfile profile = mc.getSessionService().fillProfileProperties(new GameProfile(candidate, null), false);
            if (profile.getName() == null || profile.getName().equals(nick)) {
                triedProfiles.add(candidate);
                return;
            }
            profileIds.put(alias, candidate);
            names.put(alias, profile.getName());
            notices.add(new AliasNotice(alias, null));
        } catch (RuntimeException failure) {
            triedProfiles.add(candidate);
            LOGGER.warn("Failed to look up the account behind {}", nick, failure);
        } finally {
            checking.remove(alias);
        }
    }

    private void lookupItem(UUID alias, PitMysticItem item) {
        int nonce = item.getNonce();
        try {
            String name = owner(nonce);
            if (name == null) {
                triedItems.add(nonce);
                return;
            }
            UUID id = lookupId(name);
            if (id != null) profileIds.put(alias, id);
            names.put(alias, name);
            notices.add(new AliasNotice(alias, item.getDisplayName() + "§7 (nonce " + nonce + ")"));
        } catch (IOException | RuntimeException failure) {
            triedItems.add(nonce);
            LOGGER.warn("Failed to look up the owner of nonce {}", nonce, failure);
        } finally {
            checking.remove(alias);
        }
    }

    private void startLookup(UUID alias, Runnable task) {
        checking.add(alias);
        Thread thread = new Thread(task, "tera-denicker");
        thread.setDaemon(true);
        thread.start();
    }

    private void update(ClientTickEndEvent event) {
        if (mc.getNetHandler() == null || !HypixelUtils.isInPit()) return;
        AliasNotice notice;
        while ((notice = notices.poll()) != null) {
            NetworkPlayerInfo info = HypixelUtils.playerInfo(notice.alias);
            String tab = info == null ? "" : HypixelUtils.tabName(info);
            MessageUtils.send(MessageLevel.INFO, "§fDenicked " + tab + "§f: §c§l"
                    + aliasName(notice.alias) + (notice.evidence == null ? "" : "§7 via " + notice.evidence));
        }
        for (EntityOtherPlayerMP player : HypixelUtils.players()) {
            UUID alias = player.getUniqueID();
            if (!HypixelUtils.isSyntheticId(alias) || names.containsKey(alias) || checking.contains(alias)) continue;
            UUID id = candidateId(player);
            if (id != null && !triedProfiles.contains(id)) {
                String nick = player.getName();
                startLookup(alias, () -> lookupProfile(alias, id, nick));
            } else if (itemLookup.get()) {
                PitMysticItem item = candidate(player);
                if (item != null) startLookup(alias, () -> lookupItem(alias, item));
            }
        }
    }

    private void display(DisplayNameEvent event) {
        if (!(event.getPlayer() instanceof EntityOtherPlayerMP)) return;
        EntityOtherPlayerMP player = (EntityOtherPlayerMP) event.getPlayer();
        UUID alias = player.getUniqueID();
        if (!HypixelUtils.isSyntheticId(alias) || !HypixelUtils.isPlayer(player)) return;
        String name = aliasName(alias);
        String suffix = name == null ? "§7 [§cN§7]" : "§7 (§c§l" + name + "§7)";
        event.setName(new ChatComponentText("").appendSibling(event.getName()).appendSibling(new ChatComponentText(suffix)));
    }

    private void tab(TabNameEvent event) {
        UUID alias = event.getInfo().getGameProfile().getId();
        if (!HypixelUtils.isSyntheticId(alias)) return;
        String name = aliasName(alias);
        event.setName(name != null && mc.thePlayer != null && mc.thePlayer.isSneaking()
                ? "§c§l" + name : event.getName() + "§7 [§cN§7]");
    }
}
