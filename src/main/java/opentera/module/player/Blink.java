package opentera.module.player;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.Packet;
import opentera.config.BooleanOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickEndEvent;
import opentera.event.network.PacketReceiveEvent;
import opentera.event.network.PacketSendEvent;
import opentera.mixin.AccessorNetworkManager;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public class Blink implements Module {
    private final Queue<Packet<?>> outgoing = new ConcurrentLinkedQueue<>();
    private final Queue<Packet<?>> incoming = new ConcurrentLinkedQueue<>();
    private IntOption limit;
    private BooleanOption holdIncoming;
    private int ticks;

    @Override
    public String getName() {
        return "Blink";
    }

    @Override
    public Category getCategory() {
        return Category.PLAYER;
    }

    @Override
    public String getDescription() {
        return "Allows you to move around without sending packets to the server, making you appear to be standing still";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        limit = general.addInt("Limit", 17, 1, 17, "t",
                "Turns off and sends the held packets after this many ticks");
        holdIncoming = general.addBoolean("Hold Incoming", true,
                "Also holds back what the server sends until the module turns off");
        ModuleToggle.register(config, false, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        ticks = 0;
        EventBus.CLIENT.register(this, PacketSendEvent.class, -3, this::onSend);
        EventBus.CLIENT.register(this, PacketReceiveEvent.class, this::onReceive);
        EventBus.CLIENT.register(this, ClientTickEndEvent.class, this::onTick);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.getNetHandler() == null || !mc.getNetHandler().getNetworkManager().isChannelOpen()) {
            outgoing.clear();
            incoming.clear();
            return;
        }
        AccessorNetworkManager network = (AccessorNetworkManager) mc.getNetHandler().getNetworkManager();
        Packet<?> packet;
        while ((packet = outgoing.poll()) != null) network.dispatchPacket(packet, null);
        while ((packet = incoming.poll()) != null) replay(packet, mc.getNetHandler());
    }

    @SuppressWarnings("unchecked")
    private static void replay(Packet<?> packet, NetHandlerPlayClient handler) {
        ((Packet<NetHandlerPlayClient>) packet).processPacket(handler);
    }

    public void onSend(PacketSendEvent event) {
        if (event.isCancelled()) return;
        outgoing.add(event.getPacket());
        event.setCancelled(true);
    }

    public void onReceive(PacketReceiveEvent event) {
        if (event.isCancelled() || !holdIncoming.get()) return;
        incoming.add(event.getPacket());
        event.setCancelled(true);
    }

    public void onTick(ClientTickEndEvent event) {
        if (Minecraft.getMinecraft().thePlayer == null || ++ticks >= limit.get()) {
            ModuleToggle.enabled(this).set(false);
        }
    }
}
