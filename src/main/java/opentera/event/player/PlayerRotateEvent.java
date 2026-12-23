package opentera.event.player;

import net.minecraft.util.MathHelper;
import opentera.game.RotationUtils;

public class PlayerRotateEvent {
    private final float lastReportedYaw;
    private final float lastReportedPitch;
    private float yaw;
    private float pitch;
    private boolean rotated;
    private boolean cancelled;

    public PlayerRotateEvent(float rotationYaw, float rotationPitch, float lastReportedYaw, float lastReportedPitch) {
        this.yaw = rotationYaw;
        this.pitch = rotationPitch;
        this.lastReportedYaw = lastReportedYaw;
        this.lastReportedPitch = lastReportedPitch;
    }

    public void rotate(float yaw, float pitch) {
        float delta = MathHelper.wrapAngleTo180_float(yaw - lastReportedYaw);
        this.yaw = (float) RotationUtils.snap(lastReportedYaw, delta + lastReportedYaw);
        this.pitch = MathHelper.clamp_float((float) RotationUtils.snap(lastReportedPitch, pitch), -90, 90);
        rotated = true;
    }

    public float getLastReportedYaw() {
        return lastReportedYaw;
    }

    public float getLastReportedPitch() {
        return lastReportedPitch;
    }

    public float getYaw() {
        return yaw;
    }

    public float getPitch() {
        return pitch;
    }

    public boolean isRotated() {
        return rotated;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }
}
