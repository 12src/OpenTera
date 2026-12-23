package opentera.game;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

public class RotationUtils {
    private static final Minecraft client = Minecraft.getMinecraft();
    public static final double STEP = 0.0096;

    public static AxisAlignedBB hitBox(Entity entity) {
        float border = entity.getCollisionBorderSize();
        return entity.getEntityBoundingBox().expand(border, border, border);
    }

    public static float smoothDelta(float current, float target, float smoothing) {
        float delta = MathHelper.wrapAngleTo180_float(target - current);
        float jitter = ThreadLocalRandom.current().nextFloat() * 0.2f - 0.1f;
        return delta * (1 - 0.5f * MathHelper.clamp_float(smoothing + jitter, 0, 1));
    }

    public static Vec3 closestVisiblePoint(Entity entity) {
        Vec3 eyes = client.thePlayer.getPositionVector().addVector(0, client.thePlayer.getEyeHeight(), 0);
        AxisAlignedBB box = hitBox(entity);
        Vec3 closest = null;
        double bestDistance = Double.POSITIVE_INFINITY;
        for (int x = 0; x < 4; x++) {
            for (int y = 0; y < 8; y++) {
                for (int z = 0; z < 4; z++) {
                    Vec3 point = new Vec3(
                            box.minX + (box.maxX - box.minX) * (x + 0.5) / 4,
                            box.minY + (box.maxY - box.minY) * (y + 0.5) / 8,
                            box.minZ + (box.maxZ - box.minZ) * (z + 0.5) / 4);
                    double distance = eyes.squareDistanceTo(point);
                    if (distance >= bestDistance) continue;
                    if (client.theWorld.rayTraceBlocks(eyes, point, false, true, false) == null) {
                        bestDistance = distance;
                        closest = point;
                    }
                }
            }
        }
        return closest;
    }

    public static Vec3 direction(float yaw, float pitch) {
        float yawRadians = -yaw * 0.017453292f - (float) Math.PI;
        float pitchRadians = -pitch * 0.017453292f;
        float horizontal = -MathHelper.cos(pitchRadians);
        return new Vec3(MathHelper.sin(yawRadians) * horizontal, MathHelper.sin(pitchRadians),
                MathHelper.cos(yawRadians) * horizontal);
    }

    public static float angleBetween(Vec3 origin, Entity first, Entity second) {
        Vec3 a = first.getPositionVector().subtract(origin);
        Vec3 b = second.getPositionVector().subtract(origin);
        double magnitude = a.lengthVector() * b.lengthVector();
        if (magnitude == 0) return 0;
        double cosine = MathHelper.clamp_double(a.dotProduct(b) / magnitude, -1, 1);
        return (float) Math.toDegrees(Math.acos(cosine));
    }

    public static float yawDifference(Vec3 position, float yaw, Entity target) {
        Vec3 offset = target.getPositionVector().subtract(position);
        float targetYaw = (float) Math.toDegrees(Math.atan2(offset.zCoord, offset.xCoord)) - 90;
        return Math.abs(MathHelper.wrapAngleTo180_float(targetYaw - yaw));
    }

    public static double distanceSquared(Vec3 point, AxisAlignedBB box) {
        double x = Math.max(Math.max(box.minX - point.xCoord, 0), point.xCoord - box.maxX);
        double y = Math.max(Math.max(box.minY - point.yCoord, 0), point.yCoord - box.maxY);
        double z = Math.max(Math.max(box.minZ - point.zCoord, 0), point.zCoord - box.maxZ);
        return x * x + y * y + z * z;
    }

    public static Vec3 rayExit(Vec3 origin, Vec3 direction, AxisAlignedBB box) {
        double exit = Double.POSITIVE_INFINITY;
        double entry = Double.NEGATIVE_INFINITY;
        double[] start = {origin.xCoord, origin.yCoord, origin.zCoord};
        double[] delta = {direction.xCoord, direction.yCoord, direction.zCoord};
        double[] min = {box.minX, box.minY, box.minZ};
        double[] max = {box.maxX, box.maxY, box.maxZ};
        for (int axis = 0; axis < 3; axis++) {
            if (Math.abs(delta[axis]) < 1e-7) {
                if (start[axis] < min[axis] || start[axis] > max[axis]) return null;
                continue;
            }
            double near = (min[axis] - start[axis]) / delta[axis];
            double far = (max[axis] - start[axis]) / delta[axis];
            entry = Math.max(entry, Math.min(near, far));
            exit = Math.min(exit, Math.max(near, far));
        }
        if (exit < Math.max(entry, 0)) return null;
        return origin.addVector(delta[0] * exit, delta[1] * exit, delta[2] * exit);
    }

    public static double snap(double previous, double value) {
        double remainder = previous - Math.floor(previous / STEP) * STEP;
        return Math.round(value / STEP) * STEP + (remainder == STEP ? 0 : remainder);
    }
}
