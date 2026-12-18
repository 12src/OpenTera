package opentera.module.pit;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.network.NetworkPlayerInfo;
import opentera.config.Anchor;
import opentera.config.BooleanOption;
import opentera.config.EnumOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ProfileList;
import opentera.pit.PitEnchantmentType;
import opentera.pit.PitMysticItem;
import opentera.ui.ThreatListWidget;
import opentera.ui.Widget;
import opentera.ui.WidgetUtils;
import opentera.util.HypixelUtils;
import opentera.util.ModuleUtils;
import opentera.util.PitUtils;

public final class ThreatListHud implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ProfileList enemy;
    private final ProfileList watch;
    private final ProfileList truce;
    private final Denicker aliases;
    private BooleanOption alignColumns;
    private BooleanOption showDistance;
    private EnumOption gearStyle;
    private BooleanOption showPrefix;
    private BooleanOption showReason;
    private BooleanOption showRegion;
    private EnumOption sort;
    private EnumOption tagStyle;
    private BooleanOption showTitle;
    private BooleanOption vanillaFont;
    private BooleanOption showWeakEnchantments;
    private BooleanOption hideInSpawn;
    private BooleanOption hideTruces;
    private BooleanOption showEnemies;
    private BooleanOption showWatched;
    private BooleanOption showTruces;
    private BooleanOption showRegularity;
    private BooleanOption showFrench;
    private BooleanOption showSomber;
    private BooleanOption showBountyHunters;
    private BooleanOption showMegaStreaks;
    private BooleanOption showNicked;
    private static final String[] GROUPS = {"Enemies & Watched", "Truced", "Nicked"};
    private final Widget[] widgets = new Widget[GROUPS.length + 1];
    private final BooleanOption[] separate = new BooleanOption[GROUPS.length];
    private final List<List<NetworkPlayerInfo>> rows = new ArrayList<>();
    private long refreshed;
    private boolean enabled;

    public ThreatListHud(ProfileList enemy, ProfileList watch, ProfileList truce, Denicker aliases) {
        this.enemy = enemy;
        this.watch = watch;
        this.truce = truce;
        this.aliases = aliases;
    }

    @Override
    public String getName() {
        return "ThreatListHUD";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Lists the players around you worth watching, most dangerous first";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        alignColumns = general.addBoolean("Align Columns", true,
                "Whether every row's columns line up in the same place instead of sitting right after each other");
        showDistance = general.addBoolean("Show Distance", true,
                "Whether to show how far away each player is and which way they are");
        gearStyle = general.addEnum("Gear Style", 1, Arrays.asList("Full", "Short", "Minimal"),
                "Whether to spell a player's gear out with enchantment levels, without them, or as short as it goes");
        showPrefix = general.addBoolean("Show Prefix", false,
                "Whether to keep the level or mega streak Hypixel puts in front of a name");
        showReason = general.addBoolean("Show Reason", true,
                "Whether to show why a listed player is on their list");
        showRegion = general.addBoolean("Show Region", true,
                "Whether to show which part of the map each player is in");
        sort = general.addEnum("Sort", 0, Arrays.asList("Enchantment", "Distance"),
                "Whether to order players by how dangerous their gear is or by how close they are, spawn last");
        tagStyle = general.addEnum("Tag Style", 0, Arrays.asList("Prefix", "None"),
                "Whether a listed player is marked by their list's letter in front of their name");
        showTitle = general.addBoolean("Show Title", true,
                "Whether to head each list with who it lists and how many");
        vanillaFont = general.addBoolean("Vanilla Font", true,
                "Whether to draw the threat list with Minecraft's own font");
        showWeakEnchantments = general.addBoolean("Show Weak Enchantments", true,
                "Whether enchantments that rarely decide a fight are listed too");
        hideInSpawn = general.addBoolean("Hide In Spawn", false,
                "Whether to drop players standing inside the Pit spawn");
        hideTruces = general.addBoolean("Hide Truces", false,
                "Whether to drop players on the truce list whatever else they match");
        ModuleConfigGroup targets = config.getOrCreateGroup("Targets");
        showEnemies = targets.addBoolean("Show Enemies", true,
                "Whether to list players on the enemy list");
        showWatched = targets.addBoolean("Show Watched", true,
                "Whether to list players on the watch list");
        showTruces = targets.addBoolean("Show Truces", true,
                "Whether to list players on the truce list");
        showRegularity = targets.addBoolean("Show Regularity", true,
                "Whether to list Regularity wearers");
        showFrench = targets.addBoolean("Show French", true,
                "Whether to list Do it like the French wearers");
        showSomber = targets.addBoolean("Show Somber", true,
                "Whether to list Somber wearers");
        showBountyHunters = targets.addBoolean("Show Bounty Hunters", false,
                "Whether to list players wearing golden leggings");
        showMegaStreaks = targets.addBoolean("Show Mega Streaks", true,
                "Whether to list players on a mega streak");
        showNicked = targets.addBoolean("Show Nicked", true,
                "Whether to list players hiding behind a nick");
        widgets[GROUPS.length] = new ThreatListWidget(this, GROUPS.length, "ThreatList", vanillaFont);
        WidgetUtils.register(config, general, widgets[GROUPS.length], Anchor.TOP_LEFT, 18, 16);
        ModuleConfigGroup options = config.getOrCreateGroup("Widgets");
        for (int i = 0; i < GROUPS.length; i++) {
            String name = GROUPS[i];
            String id = "ThreatList" + name.replaceAll("\\W", "");
            Widget widget = new ThreatListWidget(this, i, id, vanillaFont);
            widgets[i] = widget;
            separate[i] = options.addBoolean("Separate " + name, false,
                    "Whether to draw " + name + " in a widget of its own");
            separate[i].observe(value -> {
                refreshed = 0;
                if (enabled && value) WidgetUtils.show(widget);
                else WidgetUtils.hide(widget);
            });
            WidgetUtils.configure(config, widget, general.getBoolean("Hide Background"), general.getBoolean("Rounded Corners"),
                    general.getBoolean("Text Shadow"), general.getDouble("Scale"), "ThreatList", Anchor.BOTTOM_LEFT, Anchor.TOP_LEFT,
                    0, 16 * (i + 1));
        }
        ModuleUtils.init(config, true, 0, this::enable, this::disable);
    }

    private void enable() {
        enabled = true;
        WidgetUtils.show(widgets[GROUPS.length]);
        for (int i = 0; i < GROUPS.length; i++) if (separate[i].get()) WidgetUtils.show(widgets[i]);
    }

    private void disable() {
        ModuleUtils.events().unregister(this);
        enabled = false;
        for (Widget widget : widgets) WidgetUtils.hide(widget);
        refreshed = 0;
        rows.clear();
    }

    public List<NetworkPlayerInfo> rows(int index) {
        long now = Minecraft.getSystemTime();
        if (rows.isEmpty() || now - refreshed >= 50) {
            refreshed = now;
            rows.clear();
            for (int i = 0; i <= GROUPS.length; i++) rows.add(new ArrayList<>());
            if (mc.thePlayer != null) build();
        }
        return rows.get(index);
    }

    private void add(int group, NetworkPlayerInfo row) {
        rows.get(group < GROUPS.length && separate[group].get() ? group : GROUPS.length).add(row);
    }

    private void build() {
        Map<UUID, EntityOtherPlayerMP> players = HypixelUtils.playersById();
        Map<UUID, Integer> scores = new HashMap<>();
        Map<UUID, Double> distances = new HashMap<>();
        for (NetworkPlayerInfo info : HypixelUtils.tabPlayers()) {
            UUID id = info.getGameProfile().getId();
            EntityOtherPlayerMP player = players.get(id);
            int group = group(info, player);
            if (group < 0) continue;
            add(group, info);
            scores.put(id, sort.get() == 0 ? score(info, player) : 0);
            distances.put(id, player == null || PitUtils.inSpawn(player)
                    ? Double.NaN : mc.thePlayer.getDistanceSqToEntity(player));
        }
        Comparator<NetworkPlayerInfo> order = Comparator
                .comparing((NetworkPlayerInfo info) -> distances.get(info.getGameProfile().getId()).isNaN())
                .thenComparingInt(info -> -scores.get(info.getGameProfile().getId()))
                .thenComparingDouble(info -> distances.get(info.getGameProfile().getId()));
        rows.forEach(list -> list.sort(order));
    }

    private int group(NetworkPlayerInfo info, EntityOtherPlayerMP player) {
        UUID id = info.getGameProfile().getId();
        if (hideTruces.get() && truce.contains(id)) return -1;
        if (showEnemies.get() && enemy.contains(id) || showWatched.get() && watch.contains(id)) return 0;
        if (showTruces.get() && truce.contains(id)) return 1;
        if (showNicked.get() && HypixelUtils.isSyntheticId(id)) return 2;
        if (player == null || hideInSpawn.get() && PitUtils.inSpawn(player)) return -1;
        if (showRegularity.get() && PitUtils.hasEnchantment(player, PitEnchantmentType.P_REGULARITY)
                || showFrench.get() && PitUtils.hasEnchantment(player, PitEnchantmentType.P_DO_IT_LIKE_THE_FRENCH)
                || showSomber.get() && PitUtils.hasEnchantment(player, PitEnchantmentType.P_SOMBER)
                || showBountyHunters.get() && PitUtils.wearsGoldPants(player)
                || showMegaStreaks.get() && PitUtils.onStreak(info)) return GROUPS.length;
        return -1;
    }

    private int score(NetworkPlayerInfo info, EntityOtherPlayerMP player) {
        UUID id = info.getGameProfile().getId();
        int value = enemy.contains(id) || watch.contains(id) ? 3000000 : truce.contains(id) ? 2000000 : 0;
        if (PitUtils.onStreak(info)) value += 500000;
        if (HypixelUtils.isSyntheticId(id)) value += 50000;
        if (player == null) return value;
        if (PitUtils.hasEnchantment(player, PitEnchantmentType.P_SOMBER)) value += 400000;
        if (PitUtils.hasEnchantment(player, PitEnchantmentType.P_REGULARITY)) value += 300000;
        if (PitUtils.hasEnchantment(player, PitEnchantmentType.P_DO_IT_LIKE_THE_FRENCH)) value += 200000;
        if (PitUtils.wearsGoldPants(player)) value += 100000;
        PitMysticItem item = PitMysticItem.fromItemStack(player.getEquipmentInSlot(2));
        return item == null ? value : value + item.getTotalLevel();
    }

    public String title(int group) {
        return showTitle.get() ? (group == GROUPS.length ? "Threats" : GROUPS[group]) : "";
    }

    public boolean aligned() {
        return alignColumns.get();
    }

    private String gear(EntityOtherPlayerMP player) {
        boolean minimal = gearStyle.get() == 2;
        PitMysticItem item = PitMysticItem.fromItemStack(player.getEquipmentInSlot(2));
        if (item != null) {
            String overview = item.getMysticOverview(showWeakEnchantments.get(), gearStyle.get() == 0,
                    minimal ? PitMysticItem.COMPACT_SEPARATOR : PitMysticItem.SEPARATOR);
            if (!overview.isEmpty()) return overview;
        }
        if (PitUtils.wearsGoldPants(player)) return minimal ? "§6§lBhunter" : "§6§lBounty Hunter";
        if (PitUtils.wearsMaterial(player, "diamond")) return minimal ? "§b§lDiamond" : "§b§lShop Diamond";
        if (PitUtils.wearsMaterial(player, "chainmail")) return minimal ? "§f§lChain" : "§f§lChainmail";
        if (PitUtils.wearsMaterial(player, "iron")) return minimal ? "§f§lIron" : "§f§lIron Pack";
        return PitUtils.missingArmor(player) ? "§f§lNaked" : "";
    }

    public String[] columns(NetworkPlayerInfo info, EntityOtherPlayerMP player) {
        UUID id = info.getGameProfile().getId();
        ProfileList list = enemy.contains(id) ? enemy : watch.contains(id) ? watch : truce.contains(id) ? truce : null;
        String name = HypixelUtils.tabName(info);
        if (!showPrefix.get()) name = HypixelUtils.shortTabName(name);
        if (HypixelUtils.isSyntheticId(id)) {
            String alias = aliases.aliasName(id);
            name = alias != null && mc.thePlayer.isSneaking() ? "§c§l" + alias : name + " §7[§cN§7]";
        }
        String reason = list == null || !showReason.get() ? null : list.find(id).getReason();
        return new String[]{list != null && tagStyle.get() == 0 ? list.getMarker() : "", name,
                player == null ? "§7UNKNOWN" : gear(player),
                player != null && showRegion.get() ? PitUtils.region(player) : "",
                player != null && showDistance.get() && !PitUtils.inSpawn(player) ? PitUtils.distanceLabel(player) : "",
                player != null && showDistance.get() ? PitUtils.direction(player) : "", reason == null ? "" : reason};
    }
}
