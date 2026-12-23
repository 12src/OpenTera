package opentera.module.client;

import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.client.C17PacketCustomPayload;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.network.HandshakeEvent;
import opentera.event.network.ModListEvent;
import opentera.event.network.PacketSendEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public final class ModHider implements Module {
    private BooleanOption hideAll;

    @Override
    public String getName() {
        return "ModHider";
    }

    @Override
    public Category getCategory() {
        return Category.CLIENT;
    }

    @Override
    public String getDescription() {
        return "Hides the mod from the mod list the server is sent";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        hideAll = general.addBoolean("Hide All Mods", false,
                "Whether every mod is hidden by connecting as a vanilla client, rather than this mod alone");
        ModuleToggle.register(config, true, 0, this::enable, () -> EventBus.CLIENT.unregister(this));
    }

    private void enable() {
        EventBus.CLIENT.register(this, HandshakeEvent.class, event -> {
            if (hideAll.get()) event.setIp(event.getIp().replace("\0FML\0", ""));
        });
        EventBus.CLIENT.register(this, ModListEvent.class, event -> event.getMods().remove("tera"));
        EventBus.CLIENT.register(this, PacketSendEvent.class, event -> {
            if (!hideAll.get() || !(event.getPacket() instanceof C17PacketCustomPayload)) return;
            C17PacketCustomPayload payload = (C17PacketCustomPayload) event.getPacket();
            if (!"MC|Brand".equals(payload.getChannelName())) return;
            PacketBuffer data = payload.getBufferData();
            data.clear();
            data.writeString("vanilla");
        });
    }
}
