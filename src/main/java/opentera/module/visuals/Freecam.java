package opentera.module.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.util.MovementInput;
import opentera.config.DoubleOption;
import opentera.config.ModuleConfig;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.render.CameraDetachEvent;
import opentera.event.render.CameraTurnEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public class Freecam implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private DoubleOption speed;
    private FreecamPlayer camera;
    private MovementInput previousInput;

    @Override
    public String getSuffix() {
        return speed.format(speed.get());
    }

    @Override
    public String getName() {
        return "Freecam";
    }

    @Override
    public Category getCategory() {
        return Category.VISUALS;
    }

    @Override
    public String getDescription() {
        return "Detaches the camera from the player and flies it around";
    }

    @Override
    public void init(ModuleConfig config) {
        speed = config.getOrCreateGroup("General").addDouble("Speed", 1, 0.1, 5, 1, " b/t",
                "How far the camera flies each tick");
        ModuleToggle.register(config, false, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, CameraDetachEvent.class, this::onDetach);
        EventBus.CLIENT.register(this, CameraTurnEvent.class, this::onTurn);
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, this::onTick);
        if (mc.theWorld == null || mc.thePlayer == null) return;
        camera = new FreecamPlayer(mc.theWorld, speed);
        mc.theWorld.addEntityToWorld(-20250705, camera);
        previousInput = mc.thePlayer.movementInput;
        mc.thePlayer.movementInput = new MovementInput();
        mc.setRenderViewEntity(camera);
        mc.renderGlobal.loadRenderers();
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
        if (camera == null) return;
        if (mc.theWorld != null) mc.theWorld.removeEntityFromWorld(camera.getEntityId());
        camera = null;
        if (mc.thePlayer == null) return;
        mc.thePlayer.movementInput = previousInput;
        mc.setRenderViewEntity(mc.thePlayer);
        mc.renderGlobal.loadRenderers();
    }

    public void onTick(ClientTickStartEvent event) {
        if (camera == null || mc.thePlayer == null || mc.thePlayer.isDead || camera.worldObj != mc.theWorld) {
            ModuleToggle.enabled(this).set(false);
        }
    }

    public void onDetach(CameraDetachEvent event) {
        if (camera != null) event.setDetached(true);
    }

    public void onTurn(CameraTurnEvent event) {
        if (camera == null) return;
        camera.setAngles(event.getYaw(), event.getPitch());
        event.setCancelled(true);
    }
}
