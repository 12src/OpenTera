package opentera.module.player;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.util.MovementInput;
import opentera.config.ModuleConfig;
import opentera.event.EventBus;
import opentera.event.input.MovementInputUpdateEvent;
import opentera.event.network.PacketReceiveEvent;
import opentera.event.network.PacketSendEvent;
import opentera.event.player.PlayerRotateEvent;
import opentera.event.player.PlayerTickEndEvent;
import opentera.event.player.PlayerTickStartEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public class Stasis implements Module {
    private static final float[] YAW_OFFSETS = {0, 1, 0, -1};
    private static final float[] PITCH_OFFSETS = {-1, 0, 1, 0};

    private float lastYaw;
    private float lastPitch;
    private int offsetIndex;
    private double motionX;
    private double motionY;
    private double motionZ;
    private volatile S12PacketEntityVelocity pendingVelocity;
    private boolean applyingVelocity;

    @Override
    public String getName() {
        return "Stasis";
    }

    @Override
    public Category getCategory() {
        return Category.PLAYER;
    }

    @Override
    public String getDescription() {
        return "Stops moving and holds back every position packet, leaving the server your last position";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleToggle.register(config, false, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        pendingVelocity = null;
        applyingVelocity = false;
        EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
        if (player != null) saveMotion(player);
        EventBus.CLIENT.register(this, MovementInputUpdateEvent.class, this::onInput);
        EventBus.CLIENT.register(this, PacketReceiveEvent.class, this::onReceive);
        EventBus.CLIENT.register(this, PacketSendEvent.class, this::onSend);
        EventBus.CLIENT.register(this, PlayerRotateEvent.class, -1, this::onRotate);
        EventBus.CLIENT.register(this, PlayerTickStartEvent.class, this::onTickStart);
        EventBus.CLIENT.register(this, PlayerTickEndEvent.class, this::onTickEnd);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
        EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
        if (player == null) return;
        player.motionX = motionX;
        player.motionY = motionY;
        player.motionZ = motionZ;
    }

    private void saveMotion(EntityPlayerSP player) {
        motionX = player.motionX;
        motionY = player.motionY;
        motionZ = player.motionZ;
    }

    public void onReceive(PacketReceiveEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.getPacket() instanceof S08PacketPlayerPosLook) {
            mc.addScheduledTask(() -> ModuleToggle.enabled(this).set(false));
            return;
        }
        if (!(event.getPacket() instanceof S12PacketEntityVelocity)) return;
        S12PacketEntityVelocity velocity = (S12PacketEntityVelocity) event.getPacket();
        if (mc.thePlayer == null || velocity.getEntityID() != mc.thePlayer.getEntityId()) return;
        pendingVelocity = velocity;
        event.setCancelled(true);
    }

    public void onTickStart(PlayerTickStartEvent event) {
        S12PacketEntityVelocity velocity = pendingVelocity;
        pendingVelocity = null;
        applyingVelocity = velocity != null;
        EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
        player.motionX = applyingVelocity ? velocity.getMotionX() / 8000.0 : 0;
        player.motionY = applyingVelocity ? velocity.getMotionY() / 8000.0 : 0;
        player.motionZ = applyingVelocity ? velocity.getMotionZ() / 8000.0 : 0;
    }

    public void onTickEnd(PlayerTickEndEvent event) {
        if (!applyingVelocity) return;
        applyingVelocity = false;
        saveMotion(Minecraft.getMinecraft().thePlayer);
    }

    public void onInput(MovementInputUpdateEvent event) {
        if (applyingVelocity) return;
        MovementInput input = event.getMovementInput();
        input.moveForward = 0;
        input.moveStrafe = 0;
    }

    public void onRotate(PlayerRotateEvent event) {
        EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
        boolean unchanged = player.rotationYaw == lastYaw && player.rotationPitch == lastPitch;
        lastYaw = player.rotationYaw;
        lastPitch = player.rotationPitch;
        if (!unchanged || event.isCancelled() || event.isRotated()) return;
        event.rotate(event.getYaw() + YAW_OFFSETS[offsetIndex] * 0.0096F,
                event.getPitch() + PITCH_OFFSETS[offsetIndex] * 0.0096F);
        offsetIndex = (offsetIndex + 1) % YAW_OFFSETS.length;
    }

    public void onSend(PacketSendEvent event) {
        if (!(event.getPacket() instanceof C03PacketPlayer)) return;
        if (event.getPacket() instanceof C03PacketPlayer.C05PacketPlayerLook || applyingVelocity) return;
        event.setCancelled(true);
    }
}
