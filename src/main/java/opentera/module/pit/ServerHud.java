package opentera.module.pit;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.util.EnumChatFormatting;
import opentera.config.Anchor;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.module.Category;
import opentera.module.Module;
import opentera.pit.PitMapType;
import opentera.ui.ServerWidget;
import opentera.ui.WidgetUtils;
import opentera.util.HypixelUtils;
import opentera.util.ModuleUtils;
import opentera.util.PitUtils;

public class ServerHud implements Module {
    private long lastUpdate;
    private int[] counts;
    private ServerWidget widget;

    @Override
    public String getName() {
        return "ServerHUD";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Counts the players on the server and how many of them are out of spawn or at mid";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup group = config.getOrCreateGroup("General");
        BooleanOption vanilla = group.addBoolean("Vanilla Font", true,
                "Whether to draw the server stats with Minecraft's own font");
        widget = new ServerWidget(vanilla, this);
        WidgetUtils.register(config, group, widget, "StreakStats", Anchor.BOTTOM_LEFT, Anchor.BOTTOM_RIGHT, -16, 0, false);
        ModuleUtils.init(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        WidgetUtils.show(widget);
    }

    public void onDisable() {
        WidgetUtils.hide(widget);
    }

    public int[] counts() {
        long now = Minecraft.getSystemTime();
        if (counts != null && now - lastUpdate < 50) return counts;
        lastUpdate = now;
        counts = collect();
        return counts;
    }

    private static int totalPlayers() {
        Set<String> names = new HashSet<>();
        for (NetworkPlayerInfo info : HypixelUtils.tabEntries()) {
            if (HypixelUtils.isPlayer(info)) names.add(HypixelUtils.tabName(info));
        }
        return names.size();
    }

    private static int[] collect() {
        PitMapType map = PitUtils.currentMap();
        Set<UUID> seen = new HashSet<>();
        int irons = 0;
        int nons = 0;
        int midIrons = 0;
        int midNons = 0;
        for (EntityOtherPlayerMP player : HypixelUtils.players()) {
            if (!seen.add(player.getUniqueID()) || PitUtils.inSpawn(player)) continue;
            boolean iron = !PitUtils.wearsMaterial(player, "diamond");
            boolean non = HypixelUtils.tabName(player.getName()).startsWith(EnumChatFormatting.GRAY.toString());
            boolean mid = map != null && player.getDistanceSq(0, player.posY, 0) < map.getRingRadius() * map.getRingRadius();
            if (iron) irons++;
            if (non) nons++;
            if (mid && iron) midIrons++;
            if (mid && non) midNons++;
        }
        return new int[] {totalPlayers(), irons, nons, midIrons, midNons};
    }
}
