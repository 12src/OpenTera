package opentera.module.pit.hud;

import java.util.regex.Matcher;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.util.EnumChatFormatting;
import opentera.config.Anchor;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.network.PacketReceiveEvent;
import opentera.game.pit.PitUtils;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.ui.WidgetUtils;

public class StreakStatsHud implements Module {
    private volatile long started;
    private volatile long stopped;
    private volatile int kills;
    private volatile int assists;
    private volatile int xp;
    private volatile double gold;
    private StreakStatsWidget widget;

    @Override
    public String getName() {
        return "StreakStatsHUD";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Counts the kills, assists, XP and gold of your current streak, until you step into spawn";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup group = config.getOrCreateGroup("General");
        BooleanOption vanilla = group.addBoolean("Vanilla Font", true,
                "Whether to draw the streak stats with Minecraft's own font");
        widget = new StreakStatsWidget(vanilla, this);
        WidgetUtils.register(config, group, widget, "EventList", Anchor.BOTTOM_LEFT, Anchor.BOTTOM_RIGHT, -16, 0, false);
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, this::onTick);
        EventBus.CLIENT.register(this, PacketReceiveEvent.class, this::onPacket);
        WidgetUtils.show(widget);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
        WidgetUtils.hide(widget);
    }

    public long durationMillis() {
        if (started == 0) return -1;
        return (stopped == 0 ? Minecraft.getSystemTime() : stopped) - started;
    }

    public void onTick(ClientTickStartEvent event) {
        if (started == 0 || stopped != 0) return;
        EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
        if (player != null && PitUtils.inSpawn(player)) stopped = Minecraft.getSystemTime();
    }

    public void onPacket(PacketReceiveEvent event) {
        if (!(event.getPacket() instanceof S02PacketChat)) return;
        S02PacketChat packet = (S02PacketChat) event.getPacket();
        if (packet.getType() == 2) return;
        String text = EnumChatFormatting.getTextWithoutFormattingCodes(packet.getChatComponent().getUnformattedText());
        Matcher kill = PitUtils.KILL.matcher(text);
        if (kill.find() && kill.group("xp") != null) {
            addRewards(kill);
            kills++;
            return;
        }
        Matcher assist = PitUtils.ASSIST.matcher(text);
        if (assist.find()) {
            addRewards(assist);
            assists++;
        }
    }

    private void addRewards(Matcher match) {
        if (started == 0 || stopped != 0) {
            kills = 0;
            assists = 0;
            xp = 0;
            gold = 0;
            started = Minecraft.getSystemTime();
            stopped = 0;
        }
        xp += Integer.parseInt(match.group("xp"));
        gold += Double.parseDouble(match.group("gold"));
    }

    public int getKills() {
        return kills;
    }

    public int getAssists() {
        return assists;
    }

    public int getXp() {
        return xp;
    }

    public double getGold() {
        return gold;
    }
}
