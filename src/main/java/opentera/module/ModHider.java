package opentera.module;

import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.client.C17PacketCustomPayload;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.HandshakeEvent;
import opentera.event.ModListEvent;
import opentera.event.PacketSendEvent;
import opentera.util.ModuleUtils;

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
        ModuleUtils.init(config, true, 0, this::enable, () -> ModuleUtils.events().unregister(this));
    }

    private void enable() {
        ModuleUtils.events().register(this, HandshakeEvent.class, event -> {
            if (hideAll.get()) event.setIp(event.getIp().replace("\0FML\0", ""));
        });
        ModuleUtils.events().register(this, ModListEvent.class, event -> event.getMods().remove("tera"));
        ModuleUtils.events().register(this, PacketSendEvent.class, event -> {
            if (!hideAll.get() || !(event.getPacket() instanceof C17PacketCustomPayload)) return;
            C17PacketCustomPayload payload = (C17PacketCustomPayload) event.getPacket();
            if (!"MC|Brand".equals(payload.getChannelName())) return;
            PacketBuffer data = payload.getBufferData();
            data.clear();
            data.writeString("vanilla");
        });
    }
}
