package opentera.module.pit.bow;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.util.MathHelper;
import opentera.config.ModuleConfig;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.network.PacketReceiveEvent;
import opentera.event.network.PacketSendEvent;
import opentera.game.RotationUtils;
import opentera.game.pit.PitEnchantmentType;
import opentera.game.pit.PitMysticItem;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public class TelebowNoRotate implements Module {
    private static final int WINDOW = 60;
    private int ticksSinceRelease = WINDOW;
    private volatile float yaw;
    private volatile float pitch;
    private volatile boolean receivedTeleport;

    public TelebowNoRotate() {}

    @Override
    public String getName() {
        return "TelebowNoRotate";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Keeps your own view angle when a Telebow shot teleports you";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, this::onTick);
        EventBus.CLIENT.register(this, PacketReceiveEvent.class, this::onReceive);
        EventBus.CLIENT.register(this, PacketSendEvent.class, this::onSend);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
    }

    public void onSend(PacketSendEvent event) {
        if (!(event.getPacket() instanceof C07PacketPlayerDigging)) return;
        C07PacketPlayerDigging packet = (C07PacketPlayerDigging) event.getPacket();
        if (packet.getStatus() != C07PacketPlayerDigging.Action.RELEASE_USE_ITEM) return;
        EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
        if (player == null || !player.isSneaking()) return;
        PitMysticItem bow = PitMysticItem.fromItemStack(player.getHeldItem());
        if (bow != null && bow.hasEnchantment(PitEnchantmentType.B_TELEBOW)) ticksSinceRelease = 0;
    }

    public void onReceive(PacketReceiveEvent event) {
        if (!(event.getPacket() instanceof S08PacketPlayerPosLook)) return;
        EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
        if (player == null) return;
        yaw = MathHelper.wrapAngleTo180_float(player.rotationYaw + (float) (Math.random() - 0.5));
        pitch = Math.max(-90, Math.min(90, player.rotationPitch + (float) (Math.random() - 0.5)));
        receivedTeleport = true;
    }

    public void onTick(ClientTickStartEvent event) {
        boolean teleport = receivedTeleport;
        receivedTeleport = false;
        if (ticksSinceRelease >= WINDOW) return;
        ticksSinceRelease++;
        EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
        if (!teleport || player == null) return;
        player.rotationYaw = (float) RotationUtils.snap(player.rotationYaw, yaw);
        player.rotationPitch = (float) RotationUtils.snap(player.rotationPitch, pitch);
        ticksSinceRelease = WINDOW;
    }
}
