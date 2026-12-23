package opentera.game.input;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovementInput;
import opentera.event.player.PlayerRotateEvent;

public final class MoveFix {
    private static final Minecraft client = Minecraft.getMinecraft();
    public static boolean active;
    public static boolean wasActive;
    public static float cameraYaw;
    public static float cameraPitch;
    public static float reportedYaw;
    public static float reportedPitch;
    public static float prevBodyYaw;
    public static float bodyYaw;
    public static float prevHeadYaw;
    public static float headYaw;
    public static float prevPitch;
    public static float pitch;

    public static void update(EntityPlayerSP player, PlayerRotateEvent event) {
        wasActive = active;
        active = event.isRotated();
        cameraYaw = player.rotationYaw;
        cameraPitch = player.rotationPitch;
        reportedYaw = event.getYaw();
        reportedPitch = event.getPitch();
        prevBodyYaw = bodyYaw;
        bodyYaw = active ? nextBodyYaw(player, reportedYaw, bodyYaw) : player.renderYawOffset;
        prevHeadYaw = headYaw;
        headYaw = active ? reportedYaw : player.rotationYawHead;
        prevPitch = pitch;
        pitch = active ? reportedPitch : player.rotationPitch;
    }

    public static void correctInput(MovementInput input) {
        if (!active) return;
        int forward = (int) Math.signum(input.moveForward);
        int strafe = (int) Math.signum(input.moveStrafe);
        if (forward == 0 && strafe == 0) return;

        float scale = Math.max(Math.abs(input.moveForward), Math.abs(input.moveStrafe));
        float direction = movementYaw(client.thePlayer.rotationYaw, forward, strafe);
        float delta = MathHelper.wrapAngleTo180_float(direction - reportedYaw + 22.5F);
        int sector = (int) (delta + 180) / 45;
        double radians = Math.toRadians(sector * 45.0);
        input.moveForward = -Math.round((float) Math.cos(radians)) * scale;
        input.moveStrafe = Math.round((float) Math.sin(radians)) * scale;
    }

    public static float movementYaw(float yaw, float forward, float strafe) {
        if (forward < 0) yaw += 180;
        if (strafe != 0) {
            float factor = forward == 0 ? 1 : 0.5F * Math.signum(forward);
            yaw -= 90 * factor * Math.signum(strafe);
        }
        return MathHelper.wrapAngleTo180_float(yaw);
    }

    private static float nextBodyYaw(EntityPlayerSP player, float yaw, float previous) {
        float target = previous;
        double dx = player.posX - player.prevPosX;
        double dz = player.posZ - player.prevPosZ;
        if ((float) (dx * dx + dz * dz) > 0.0025F) {
            target = (float) MathHelper.atan2(dz, dx) * 180 / (float) Math.PI - 90;
        }
        if (player.swingProgress > 0) target = yaw;
        float turn = MathHelper.wrapAngleTo180_float(target - previous);
        float offset = MathHelper.wrapAngleTo180_float(yaw - (previous + turn * 0.3F));
        offset = MathHelper.clamp_float(offset, -75, 75);
        float result = yaw - offset;
        if (offset * offset > 2500) result += offset * 0.2F;
        return result;
    }
}
