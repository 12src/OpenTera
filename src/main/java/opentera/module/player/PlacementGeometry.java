package opentera.module.player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import opentera.game.RotationUtils;

final class PlacementGeometry {
    private static final int PREDICTION_TICKS = 40;
    private static final int[] FACE_SAMPLES = {4, 0, 2, 6, 8};
    private final Minecraft mc;

    PlacementGeometry(Minecraft mc) {
        this.mc = mc;
    }

    private static Vec3 rayEnd(Vec3 eyes, Vec3 look, double reach) {
        return eyes.addVector(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach);
    }

    MovingObjectPosition trace(Vec3 eyes, float yaw, float pitch) {
        double reach = mc.playerController.getBlockReachDistance();
        Vec3 look = RotationUtils.direction(yaw, pitch);
        return mc.theWorld.rayTraceBlocks(eyes, rayEnd(eyes, look, reach), false, false, false);
    }

    static boolean hits(MovingObjectPosition hit, BlockPos against, EnumFacing side) {
        return hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
                && hit.getBlockPos().equals(against) && hit.sideHit == side;
    }

    private static AxisAlignedBB box(BlockPos pos) {
        return new AxisAlignedBB(pos, pos.add(1, 1, 1));
    }

    private boolean solid(BlockPos pos) {
        Block block = mc.theWorld.getBlockState(pos).getBlock();
        return block.getMaterial() != Material.air && block.isFullCube();
    }

    private boolean replaceable(BlockPos pos) {
        return mc.theWorld.getBlockState(pos).getBlock().isReplaceable(mc.theWorld, pos);
    }

    private static boolean behindOrOnFace(Vec3 eyes, BlockPos pos, EnumFacing side) {
        double eye;
        int block;
        switch (side.getAxis()) {
            case X: eye = eyes.xCoord; block = pos.getX(); break;
            case Y: eye = eyes.yCoord; block = pos.getY(); break;
            default: eye = eyes.zCoord; block = pos.getZ();
        }
        int direction = side.getAxisDirection().getOffset();
        double plane = block + (direction > 0 ? 1.0 : 0.0);
        return (eye - plane) * direction <= 0;
    }

    static List<Vec3> points(BlockPos pos, EnumFacing side) {
        double[] center = {pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5};
        int axis = side.getAxis().ordinal();
        center[axis] += side.getAxisDirection().getOffset() * 0.5;
        List<Vec3> points = new ArrayList<>(9);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                double[] point = center.clone();
                point[(axis + 1) % 3] += (row + 0.5) / 3 - 0.5;
                point[(axis + 2) % 3] += (col + 0.5) / 3 - 0.5;
                points.add(new Vec3(point[0], point[1], point[2]));
            }
        }
        return points;
    }

    static float yaw(Vec3 eyes, Vec3 point) {
        Vec3 delta = point.subtract(eyes);
        return (float) Math.toDegrees(Math.atan2(delta.zCoord, delta.xCoord)) - 90;
    }

    static float pitch(Vec3 eyes, Vec3 point) {
        Vec3 delta = point.subtract(eyes);
        double horizontal = Math.sqrt(delta.xCoord * delta.xCoord + delta.zCoord * delta.zCoord);
        return (float) -Math.toDegrees(Math.atan2(delta.yCoord, horizontal));
    }

    static float turn(float yaw, float from) {
        return Math.abs(MathHelper.wrapAngleTo180_float(yaw - from));
    }

    static float snappedYaw(float yaw, float from) {
        return (float) RotationUtils.snap(from, MathHelper.wrapAngleTo180_float(yaw - from) + from);
    }

    static float adjustYaw(float yaw, float from, float lastTurn) {
        float delta = Math.abs(snappedYaw(yaw, from) - from);
        return delta > 2 && Math.abs(delta - lastTurn) < 0.001F ? yaw + 0.5F : yaw;
    }

    static float snappedPitch(float pitch, float from) {
        return MathHelper.clamp_float((float) RotationUtils.snap(from, pitch), -90, 90);
    }

    private boolean visible(Vec3 eyes, PlacementFace face) {
        for (int index : FACE_SAMPLES) {
            Vec3 point = face.points.get(index);
            if (hits(trace(eyes, yaw(eyes, point), pitch(eyes, point)), face.against, face.side)) return true;
        }
        return false;
    }

    private boolean crosses(Vec3 eyes, float yaw, float pitch, BlockPos pos, double margin) {
        Vec3 look = RotationUtils.direction(yaw, pitch);
        double reach = mc.playerController.getBlockReachDistance();
        return box(pos).expand(margin, margin, margin).calculateIntercept(eyes, rayEnd(eyes, look, reach)) != null;
    }

    boolean aligned(Vec3 eyes, float yaw, float pitch, PlacementAim aim) {
        return crosses(eyes, yaw, pitch, aim.against, 0)
                && crosses(eyes, yaw, pitch, aim.against.offset(aim.side), 0.1);
    }

    int forwardEdges(Vec3 eyes, float yaw, float pitch, float behind, BlockPos pos, boolean checkSpace) {
        double dx = Math.sin(Math.toRadians(behind));
        double dz = -Math.cos(Math.toRadians(behind));
        int count = 0;
        for (EnumFacing side : EnumFacing.HORIZONTALS) {
            if (side.getFrontOffsetX() * dx + side.getFrontOffsetZ() * dz <= 0.2) continue;
            BlockPos next = pos.offset(side);
            if (checkSpace && !replaceable(next)) continue;
            if (crosses(eyes, yaw, pitch, pos, -0.05) && crosses(eyes, yaw, pitch, next, 0.05)) {
                if (checkSpace) return 1;
                count++;
            }
        }
        return count;
    }

    boolean watchingEdge(Vec3 eyes, float yaw, float pitch, float behind) {
        AxisAlignedBB feet = mc.thePlayer.getEntityBoundingBox();
        int y = MathHelper.floor_double(feet.minY) - 1;
        for (int x = MathHelper.floor_double(feet.minX); x <= MathHelper.floor_double(feet.maxX); x++) {
            for (int z = MathHelper.floor_double(feet.minZ); z <= MathHelper.floor_double(feet.maxZ); z++) {
                BlockPos pos = new BlockPos(x, y, z);
                if (solid(pos) && forwardEdges(eyes, yaw, pitch, behind, pos, true) > 0) return true;
            }
        }
        return false;
    }

    List<Vec3> predict(EntityPlayerSP player) {
        List<Vec3> path = new ArrayList<>(PREDICTION_TICKS + 1);
        path.add(player.getPositionVector());
        AxisAlignedBB box = player.getEntityBoundingBox();
        double vx = player.posX - player.prevPosX;
        double vy = player.motionY;
        double vz = player.posZ - player.prevPosZ;
        double speed = Math.sqrt(vx * vx + vz * vz);
        double acceleration = player.jumpMovementFactor;
        double ax = acceleration * (speed == 0 ? 0 : vx / speed);
        double az = acceleration * (speed == 0 ? 0 : vz / speed);
        for (int step = 0; step < PREDICTION_TICKS; step++) {
            List<AxisAlignedBB> collisions = mc.theWorld.getCollidingBoundingBoxes(player, box.addCoord(vx, vy, vz));
            double dx = vx, dy = vy, dz = vz;
            for (AxisAlignedBB obstacle : collisions) dy = obstacle.calculateYOffset(box, dy);
            box = box.offset(0, dy, 0);
            for (AxisAlignedBB obstacle : collisions) dx = obstacle.calculateXOffset(box, dx);
            box = box.offset(dx, 0, 0);
            for (AxisAlignedBB obstacle : collisions) dz = obstacle.calculateZOffset(box, dz);
            box = box.offset(0, 0, dz);
            path.add(new Vec3((box.minX + box.maxX) / 2, box.minY, (box.minZ + box.maxZ) / 2));
            boolean landed = vy < 0 && vy != dy;
            vy = ((vy == dy ? vy : 0) - 0.08) * 0.98;
            if (vx != dx) vx = 0;
            if (vz != dz) vz = 0;
            if (!landed) {
                vx = vx * 0.91 + ax;
                vz = vz * 0.91 + az;
            }
        }
        return path;
    }

    Vec3 eyes(Vec3 feet) {
        return feet.addVector(0, mc.thePlayer.getEyeHeight(), 0);
    }

    List<BlockPos> footprint(Vec3 feet, int y) {
        double half = mc.thePlayer.width / 2;
        List<BlockPos> positions = new ArrayList<>(4);
        for (int x = MathHelper.floor_double(feet.xCoord - half); x <= MathHelper.floor_double(feet.xCoord + half); x++) {
            for (int z = MathHelper.floor_double(feet.zCoord - half); z <= MathHelper.floor_double(feet.zCoord + half); z++) {
                BlockPos pos = new BlockPos(x, y, z);
                if (!replaceable(pos)) return new ArrayList<>();
                positions.add(pos);
            }
        }
        return positions;
    }

    List<AxisAlignedBB> obstacles(List<Vec3> path, int from, int to) {
        EntityPlayerSP player = mc.thePlayer;
        AxisAlignedBB box = player.getEntityBoundingBox();
        List<AxisAlignedBB> obstacles = new ArrayList<>(to - from);
        for (int i = from; i < to; i++) {
            Vec3 pos = path.get(i);
            obstacles.add(box.offset(pos.xCoord - player.posX, pos.yCoord - player.posY, pos.zCoord - player.posZ));
        }
        return obstacles;
    }

    boolean canPlace(BlockPos pos, List<AxisAlignedBB> obstacles) {
        if (!replaceable(pos)) return false;
        AxisAlignedBB block = box(pos);
        for (AxisAlignedBB obstacle : obstacles) {
            if (obstacle.intersectsWith(block)) return false;
        }
        return true;
    }

    List<BlockPos> collectAnchors(Vec3 eyes) {
        List<BlockPos> anchors = new ArrayList<>();
        int radius = (int) Math.ceil(mc.playerController.getBlockReachDistance()) + 4;
        BlockPos origin = new BlockPos(eyes);
        for (BlockPos pos : BlockPos.getAllInBox(origin.add(-radius, -radius, -radius),
                origin.add(radius, radius, radius))) {
            if (solid(pos)) anchors.add(pos);
        }
        return anchors;
    }

    List<BlockPos> reachable(List<BlockPos> anchors, Vec3 eyes) {
        double reach = mc.playerController.getBlockReachDistance();
        Set<BlockPos> positions = new HashSet<>();
        for (BlockPos anchor : anchors) {
            if (RotationUtils.distanceSquared(eyes, box(anchor)) > reach * reach) continue;
            for (EnumFacing side : EnumFacing.VALUES) {
                if (behindOrOnFace(eyes, anchor, side)) continue;
                BlockPos pos = anchor.offset(side);
                if (replaceable(pos)) positions.add(pos);
            }
        }
        return new ArrayList<>(positions);
    }

    List<PlacementFace> visibleFaces(BlockPos pos, Vec3 eyes) {
        if (!mc.theWorld.checkNoEntityCollision(box(pos))) return Collections.emptyList();
        double reach = mc.playerController.getBlockReachDistance();
        List<PlacementFace> faces = new ArrayList<>();
        for (EnumFacing direction : EnumFacing.VALUES) {
            BlockPos anchor = pos.offset(direction);
            if (RotationUtils.distanceSquared(eyes, box(anchor)) > reach * reach || !solid(anchor)) continue;
            EnumFacing side = direction.getOpposite();
            if (behindOrOnFace(eyes, anchor, side)) continue;
            PlacementFace face = new PlacementFace(anchor, side, points(anchor, side));
            if (visible(eyes, face)) faces.add(face);
        }
        return faces;
    }
}
