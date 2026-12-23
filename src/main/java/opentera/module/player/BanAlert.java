package opentera.module.player;

import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.network.play.server.S38PacketPlayerListItem;
import net.minecraft.util.EnumChatFormatting;
import opentera.config.ModuleConfig;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.network.PacketReceiveEvent;
import opentera.game.HypixelUtils;
import opentera.game.chat.MessageLevel;
import opentera.game.chat.MessageUtils;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public class BanAlert implements Module {
    private final Queue<PlayerRemoval> removals = new ConcurrentLinkedQueue<>();
    private volatile int delay;

    @Override
    public String getName() {
        return "BanAlert";
    }

    @Override
    public Category getCategory() {
        return Category.PLAYER;
    }

    @Override
    public String getDescription() {
        return "Reveals the name of the player Hypixel just banned out of your lobby";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, this::onTick);
        EventBus.CLIENT.register(this, PacketReceiveEvent.class, this::onReceive);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
        removals.clear();
        delay = 0;
    }

    private void rememberRemovals(S38PacketPlayerListItem packet) {
        if (packet.getAction() != S38PacketPlayerListItem.Action.REMOVE_PLAYER) return;
        if (Minecraft.getMinecraft().getNetHandler() == null) return;
        for (S38PacketPlayerListItem.AddPlayerData entry : packet.getEntries()) {
            UUID id = entry.getProfile().getId();
            NetworkPlayerInfo info = HypixelUtils.playerInfo(id);
            if (info != null) removals.add(new PlayerRemoval(id, HypixelUtils.tabName(info), Minecraft.getSystemTime()));
        }
    }

    public void onReceive(PacketReceiveEvent event) {
        if (event.getPacket() instanceof S38PacketPlayerListItem) {
            rememberRemovals((S38PacketPlayerListItem) event.getPacket());
            return;
        }
        if (!(event.getPacket() instanceof S02PacketChat)) return;
        S02PacketChat chat = (S02PacketChat) event.getPacket();
        if (chat.getType() == 2) return;
        String text = EnumChatFormatting.getTextWithoutFormattingCodes(chat.getChatComponent().getUnformattedText());
        if (text.trim().equals("A player has been removed from your game.")) delay = 10;
    }

    public void onTick(ClientTickStartEvent event) {
        long now = Minecraft.getSystemTime();
        PlayerRemoval removal;
        while ((removal = removals.peek()) != null && now - removal.getTime() > 3000) removals.poll();
        if (delay == 0 || --delay > 0) return;
        while ((removal = removals.poll()) != null) {
            if (HypixelUtils.playerInfo(removal.getUuid()) == null) {
                MessageUtils.send(MessageLevel.WARNING, EnumChatFormatting.WHITE + "Banned " + removal.getTabName());
            }
        }
    }
}
