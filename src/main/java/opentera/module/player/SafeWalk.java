package opentera.module.player;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovementInput;
import opentera.config.DoubleOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.MovementInputUpdateEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.util.ModuleUtils;

public class SafeWalk implements Module {
    private IntOption minPitch;
    private DoubleOption edgeTolerance;

    @Override
    public String getName() {
        return "SafeWalk";
    }

    @Override
    public Category getCategory() {
        return Category.PLAYER;
    }

    @Override
    public String getDescription() {
        return "Sneaks for you before a step would carry you off a block edge while looking down";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        minPitch = general.addInt("Min Pitch", 70, 0, 90, "deg",
                "How far down you have to look for it to kick in");
        edgeTolerance = general.addDouble("Edge Tolerance", 0.1, 0.1, 0.3, 2, "b",
                "How far ahead of your current motion it looks for ground");
        ModuleUtils.init(config, false, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        ModuleUtils.events().register(this, MovementInputUpdateEvent.class, this::onInput);
    }

    public void onDisable() {
        ModuleUtils.events().unregister(this);
    }

    public boolean wouldLeaveGround(MovementInput input) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.thePlayer;
        double forward = input.moveForward;
        double strafe = input.moveStrafe;
        double length = Math.sqrt(forward * forward + strafe * strafe);
        double dx = player.motionX;
        double dz = player.motionZ;
        if (length > 0) {
            double scale = edgeTolerance.get() / length;
            double yaw = Math.toRadians(player.rotationYaw);
            dx += (strafe * Math.cos(yaw) - forward * Math.sin(yaw)) * scale;
            dz += (forward * Math.cos(yaw) + strafe * Math.sin(yaw)) * scale;
        }
        AxisAlignedBB next = player.getEntityBoundingBox().offset(dx, 0, dz);
        AxisAlignedBB floor = new AxisAlignedBB(next.minX, next.minY - 0.05, next.minZ,
                next.maxX, next.minY, next.maxZ);
        return mc.theWorld.getCollidingBoundingBoxes(player, floor).isEmpty();
    }

    public void onInput(MovementInputUpdateEvent event) {
        EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
        MovementInput input = event.getMovementInput();
        if (!player.onGround || input.moveForward > 0 || player.rotationPitch < minPitch.get()) return;
        if (wouldLeaveGround(input)) input.sneak = true;
    }
}
