package opentera.module.pit;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import com.mojang.util.UUIDTypeAdapter;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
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
import opentera.event.ClientTickEndEvent;
import opentera.event.DisplayNameEvent;
import opentera.event.PacketReceiveEvent;
import opentera.event.TabListEvent;
import opentera.event.TabNameEvent;
import opentera.event.WorldUnloadEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.pit.PitMysticItem;
import opentera.util.HypixelUtils;
import opentera.util.MessageLevel;
import opentera.util.MessageUtils;
import opentera.util.ModuleUtils;
import opentera.util.NetworkUtils;
import org.apache.logging.log4j.LogManager;

public final class Denicker implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private BooleanOption itemLookup;
    private static final Pattern OWNER = Pattern.compile("^(\\[[IVXL-]*?\\d+?] )(?:\\[([\\w+]+)] )?(\\w+)$");
    private static final Gson GSON = new Gson();
    private static final int[] SLOTS = {1, 4, 3, 0, 2};
    private final Map<UUID, GameProfile> aliases = new ConcurrentHashMap<>();
    private final Set<UUID> checking = new HashSet<>();
    private final Set<UUID> triedProfiles = new HashSet<>();
    private final Set<Integer> triedItems = new HashSet<>();
    private final Queue<AliasNotice> notices = new ArrayDeque<>();
    private ExecutorService worker;
    private int generation;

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
        ModuleUtils.init(config, true, 0, this::enable, this::disable);
    }

    private void enable() {
        worker = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "tera-denicker");
            thread.setDaemon(true);
            return thread;
        });
        ModuleUtils.events().register(this, TabListEvent.class,
                event -> event.setEntries(HypixelUtils.filterDuplicates(event.getEntries())));
        ModuleUtils.events().register(this, WorldUnloadEvent.class, event -> clear());
        ModuleUtils.events().register(this, ClientTickEndEvent.class, this::update);
        ModuleUtils.events().register(this, DisplayNameEvent.class, this::display);
        ModuleUtils.events().register(this, PacketReceiveEvent.class, this::receive);
        ModuleUtils.events().register(this, TabNameEvent.class, this::tab);
    }

    private void disable() {
        ModuleUtils.events().unregister(this);
        worker.shutdownNow();
        clear();
    }

    public GameProfile resolve(UUID alias) {
        return aliases.get(alias);
    }

    public String aliasName(UUID alias) {
        GameProfile profile = resolve(alias);
        return profile == null ? null : profile.getName();
    }

    private void clear() {
        generation++;
        aliases.clear();
        checking.clear();
        triedProfiles.clear();
        triedItems.clear();
        notices.clear();
    }

    private void receive(PacketReceiveEvent event) {
        if (event.getPacket() instanceof S01PacketJoinGame || event.getPacket() instanceof S07PacketRespawn) {
            mc.addScheduledTask(this::clear);
        }
    }

    private PitMysticItem candidate(EntityOtherPlayerMP player) {
        for (int slot : SLOTS) {
            PitMysticItem item = PitMysticItem.fromItemStack(player.getEquipmentInSlot(slot));
            if (item == null || Math.abs(item.getNonce()) < 10 || triedItems.contains(item.getNonce())) continue;
            if (item.getEnchantments().stream().anyMatch(enchantment -> enchantment.getType().isRare())) return item;
        }
        return null;
    }

    private static GameProfile owner(int nonce) throws IOException {
        JsonObject result = GSON.fromJson(NetworkUtils.get("https://pitpal.rocks/api/listings/items/nonce" + nonce),
                JsonObject.class);
        String name = listingName(result);
        if (name == null) return null;
        return lookupProfile(name);
    }

    private static String listingName(JsonObject result) {
        if (result == null || !result.has("sucess") || !result.get("sucess").isJsonPrimitive()
                || !result.get("sucess").getAsBoolean() || !result.has("data") || !result.get("data").isJsonArray()) return null;
        JsonArray data = result.getAsJsonArray("data");
        if (data == null || data.size() == 0 || !data.get(0).isJsonObject()) return null;
        JsonObject listing = data.get(0).getAsJsonObject();
        if (!listing.has("ownerusername") || !listing.get("ownerusername").isJsonPrimitive()) return null;
        Matcher match = OWNER.matcher(EnumChatFormatting.getTextWithoutFormattingCodes(listing.get("ownerusername").getAsString()));
        if (!match.matches() || !("MVP++".equals(match.group(2)) || "YOUTUBER".equals(match.group(2)))) return null;
        return match.group(3).length() <= 16 ? match.group(3) : null;
    }

    private static GameProfile lookupProfile(String name) throws IOException {
        JsonObject profile = GSON.fromJson(NetworkUtils.get("https://api.mojang.com/users/profiles/minecraft/" + name),
                JsonObject.class);
        if (profile == null || !profile.has("id") || !profile.get("id").isJsonPrimitive()) return null;
        return new GameProfile(UUIDTypeAdapter.fromString(profile.get("id").getAsString()), name);
    }

    private static GameProfile profile(UUID id) throws IOException {
        JsonObject result = GSON.fromJson(NetworkUtils.get("https://api.mojang.com/user/profile/" + id), JsonObject.class);
        if (result == null || !result.has("name") || !result.get("name").isJsonPrimitive()) return null;
        String name = result.get("name").getAsString();
        return name.matches("\\w{1,16}") ? new GameProfile(id, name) : null;
    }

    private void lookup(EntityOtherPlayerMP player, UUID id, PitMysticItem item) {
        UUID alias = player.getUniqueID();
        int request = generation;
        String name = player.getName();
        String evidence = item == null ? null : item.getDisplayName() + "§7 (nonce " + item.getNonce() + ")";
        checking.add(alias);
        worker.execute(() -> {
            GameProfile result = null;
            try {
                result = item == null ? profile(id) : owner(item.getNonce());
            } catch (IOException | RuntimeException failure) {
                LogManager.getLogger(Denicker.class).warn("Could not resolve player alias", failure);
            }
            GameProfile resolved = result;
            mc.addScheduledTask(() -> {
                if (generation != request) return;
                checking.remove(alias);
                if (resolved == null || name.equals(resolved.getName()) || player.worldObj != mc.theWorld
                        || mc.theWorld == null || mc.theWorld.getPlayerEntityByUUID(alias) != player) return;
                aliases.put(alias, resolved);
                notices.add(new AliasNotice(alias, evidence));
            });
        });
    }

    private void update(ClientTickEndEvent event) {
        if (mc.getNetHandler() == null || !HypixelUtils.isInPit()) return;
        while (!notices.isEmpty()) {
            AliasNotice notice = notices.remove();
            NetworkPlayerInfo info = HypixelUtils.playerInfo(notice.alias);
            if (info == null) continue;
            MessageUtils.send(MessageLevel.INFO, "§fDenicked " + HypixelUtils.tabName(info) + "§f: §c§l"
                    + aliasName(notice.alias) + (notice.evidence == null ? "" : "§7 via " + notice.evidence));
        }
        for (EntityOtherPlayerMP player : HypixelUtils.players()) {
            UUID alias = player.getUniqueID();
            if (!HypixelUtils.isSyntheticId(alias) || checking.contains(alias) || aliases.containsKey(alias)) continue;
            if (!triedProfiles.contains(alias)) {
                String tab = HypixelUtils.tabName(player.getName());
                for (NetworkPlayerInfo entry : HypixelUtils.tabEntries()) {
                    UUID id = entry.getGameProfile().getId();
                    if (HypixelUtils.isSyntheticId(id) || !tab.equals(HypixelUtils.tabName(entry))) continue;
                    triedProfiles.add(alias);
                    lookup(player, id, null);
                    break;
                }
            }
            if (checking.contains(alias) || !itemLookup.get()) continue;
            PitMysticItem item = candidate(player);
            if (item == null) continue;
            triedItems.add(item.getNonce());
            lookup(player, null, item);
        }
    }

    private void display(DisplayNameEvent event) {
        UUID alias = event.getPlayer().getUniqueID();
        if (!(event.getPlayer() instanceof EntityOtherPlayerMP) || !HypixelUtils.isSyntheticId(alias)
                || !HypixelUtils.isPlayer((EntityOtherPlayerMP) event.getPlayer())) return;
        String name = aliasName(alias);
        String suffix = name == null ? " §7[§cN§7]" : " §7(§c§l" + name + "§7)";
        event.setName(new ChatComponentText("").appendSibling(event.getName()).appendSibling(new ChatComponentText(suffix)));
    }

    private void tab(TabNameEvent event) {
        UUID alias = event.getInfo().getGameProfile().getId();
        if (!HypixelUtils.isSyntheticId(alias)) return;
        String name = aliasName(alias);
        event.setName(name != null && mc.thePlayer != null && mc.thePlayer.isSneaking()
                ? "§c§l" + name : event.getName() + " §7[§cN§7]");
    }
}
