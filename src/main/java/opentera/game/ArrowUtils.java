package opentera.game;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

public class ArrowUtils {
    public static List<Vec3> trajectory(EntityArrow arrow) {
        List<Vec3> points = new ArrayList<>();
        double x = arrow.posX;
        double y = arrow.posY;
        double z = arrow.posZ;
        double vx = arrow.motionX;
        double vy = arrow.motionY;
        double vz = arrow.motionZ;
        for (int tick = 0; tick < 200; tick++) {
            Vec3 position = new Vec3(x, y, z);
            x += vx;
            y += vy;
            z += vz;
            Vec3 next = new Vec3(x, y, z);
            points.add(position);
            MovingObjectPosition hit = arrow.worldObj.rayTraceBlocks(position, next, true, true, false);
            if (hit != null) {
                points.add(hit.hitVec);
                break;
            }
            vx *= 0.99;
            vy = vy * 0.99 - 0.05;
            vz *= 0.99;
        }
        return points;
    }

    public static double solvePitch(double distance, double drop) {
        double angle = Math.toRadians(45);
        for (int i = 0; i < 50; i++) {
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double remaining = 1 - distance / (300 * cos);
            if (remaining <= 0) return Double.NaN;
            double error = drop + distance * sin / cos + 5 * distance / (3 * cos) + 500 * Math.log(remaining);
            double slope = distance / (cos * cos) + 5 * distance * sin / (3 * cos * cos) * (1 - 1 / remaining);
            if (Math.abs(slope) < 1e-6) break;
            double next = angle - error / slope;
            double change = Math.abs(next - angle);
            angle = next;
            if (change < 1e-9) break;
        }
        return -Math.toDegrees(angle);
    }
}
