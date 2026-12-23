package opentera.module.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.player.AttackEntityEvent;
import opentera.event.player.PlayerTickStartEvent;
import opentera.game.pit.PitEnchantmentType;
import opentera.game.pit.PitUtils;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public final class KeepSprint implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private BooleanOption forwardOnly;
    private BooleanOption notHurt;
    private BooleanOption disableInSpawn;
    private BooleanOption requiresSomber;
    private boolean armed;
    private boolean resume;
    private BooleanOption displacementOverride;

    @Override
    public String getName() {
        return "KeepSprint";
    }

    @Override
    public Category getCategory() {
        return Category.COMBAT;
    }

    @Override
    public String getDescription() {
        return "Drops a hit that would cost you sprint while jump is held, then sprints again on landing";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        forwardOnly = general.addBoolean("Forward Only", true,
                "Whether to run only while moving in the direction you face");
        notHurt = general.addBoolean("Not Hurt", true,
                "Whether to skip while the hurt cooldown is still fresh");
        disableInSpawn = general.addBoolean("Disable In Spawn", true,
                "Whether to stop while inside the Pit spawn");
        requiresSomber = general.addBoolean("Requires Somber", false,
                "Whether to run only while wearing Somber pants");
        ModuleToggle.register(config, false, 0, this::enable, this::disable);
    }

    private void enable() {
        EventBus.CLIENT.register(this, AttackEntityEvent.class, this::attack);
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, this::tick);
        EventBus.CLIENT.register(this, PlayerTickStartEvent.class, this::land);
    }

    private void disable() {
        EventBus.CLIENT.unregister(this);
        armed = resume = false;
    }

    boolean wouldCancel(Entity target) {
        return armed && target instanceof EntityPlayer && mc.thePlayer.isSprinting();
    }

    public boolean suppressSprint() {
        return armed && resume;
    }

    void setDisplacementOverride(BooleanOption override) {
        displacementOverride = override;
    }

    private void tick(ClientTickStartEvent event) {
        armed = false;
        if (!mc.gameSettings.keyBindJump.isKeyDown()) return;
        EntityPlayerSP player = mc.thePlayer;
        if (player == null) return;
        if (disableInSpawn.get() && PitUtils.inSpawn(player)) return;
        if (forwardOnly.get()) {
            double yaw = Math.toRadians(player.rotationYaw);
            if (-Math.sin(yaw) * player.motionX + Math.cos(yaw) * player.motionZ <= 0.1) return;
        }
        if (notHurt.get() && player.hurtTime > 0) return;
        armed = !requiresSomber.get() || PitUtils.hasEnchantment(player, PitEnchantmentType.P_SOMBER);
    }

    private void attack(AttackEntityEvent event) {
        if (event.isCancelled() || displacementOverride != null && displacementOverride.get()) return;
        if (!wouldCancel(event.getTarget())) return;
        event.setCancelled(true);
        mc.thePlayer.setSprinting(false);
        KeyBinding.setKeyBindState(mc.gameSettings.keyBindSprint.getKeyCode(), false);
        resume = true;
    }

    private void land(PlayerTickStartEvent event) {
        EntityPlayerSP player = mc.thePlayer;
        if (!resume || !player.onGround || mc.currentScreen != null) return;
        resume = false;
        if (!player.isCollidedHorizontally && !player.isSneaking() && !player.isRiding() && !player.isUsingItem()) {
            KeyBinding.setKeyBindState(mc.gameSettings.keyBindSprint.getKeyCode(), true);
        }
    }
}
