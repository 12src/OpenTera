package opentera.module.player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import static opentera.module.player.PlacementGeometry.*;

final class PlacementPlanner {
    private static final int MAX_DEPTH = 8;
    private final PlacementGeometry geometry;
    private final float behind;
    private final float yaw;
    private final float pitch;
    private final float lastTurn;
    private final Integer lockedFloor;
    private List<BlockPos> anchors;
    private final Map<Vec3, List<BlockPos>> destinations = new HashMap<>();
    private final Map<Vec3, Map<BlockPos, PlacementAim>> aims = new HashMap<>();

    PlacementPlanner(PlacementGeometry geometry, float behind, float yaw, float pitch, float lastTurn, Integer lockedFloor) {
        this.geometry = geometry;
        this.behind = behind;
        this.yaw = yaw;
        this.pitch = pitch;
        this.lastTurn = lastTurn;
        this.lockedFloor = lockedFloor;
    }

    private PlacementAim aim(BlockPos pos, Vec3 eyes) {
        List<PlacementFace> faces = geometry.visibleFaces(pos, eyes);
        if (faces.isEmpty()) return null;
        List<PlacementAim> straight = new ArrayList<>();
        List<PlacementAim> angled = new ArrayList<>();
        float adjusted = adjustYaw(behind, yaw, lastTurn);
        for (PlacementFace face : faces) {
            straight.add(new PlacementAim(face.against, face.side, adjusted, pitch));
            for (Vec3 point : face.points) {
                float targetPitch = pitch(eyes, point);
                straight.add(new PlacementAim(face.against, face.side, adjusted, targetPitch));
                angled.add(new PlacementAim(face.against, face.side,
                        adjustYaw(yaw(eyes, point), yaw, lastTurn), targetPitch));
            }
        }
        straight.sort(Comparator.comparingDouble(a -> Math.abs(a.pitch - pitch)));
        angled.sort(Comparator.comparingDouble(a -> turn(a.yaw, yaw)));
        straight.addAll(angled);
        for (PlacementAim aim : straight) {
            MovingObjectPosition hit = geometry.trace(eyes, snappedYaw(aim.yaw, yaw), snappedPitch(aim.pitch, pitch));
            if (hits(hit, aim.against, aim.side)) return aim;
        }
        return null;
    }

    private PlacementAim search(List<BlockPos> starts, int depth, Vec3 eyes, List<AxisAlignedBB> obstacles,
                                boolean requireAlignment, Vec3 preference) {
        Map<BlockPos, PlacementAim> cache = aims.computeIfAbsent(eyes, key -> new HashMap<>());
        List<BlockPos> goals = destinations.computeIfAbsent(eyes, origin -> geometry.reachable(anchors, origin));
        if (goals.isEmpty()) return null;
        PriorityQueue<PathNode> open = new PriorityQueue<>(Comparator.comparingDouble(PathNode::priority));
        Set<BlockPos> visited = new HashSet<>();
        for (BlockPos pos : starts) {
            double bias = preference == null ? 0 : 0.1 * Math.hypot(pos.getX() + 0.5 - preference.xCoord,
                    pos.getZ() + 0.5 - preference.zCoord);
            enqueue(open, pos, 1, goals, depth, bias);
        }
        int expanded = 0;
        while (!open.isEmpty()) {
            PathNode node = open.poll();
            if (node.deferred) {
                PlacementAim aim = cache.get(node.pos);
                aim.pathLength = node.cost;
                return aim;
            }
            if (!visited.add(node.pos)) continue;
            if (node.distance == 0) {
                if (!cache.containsKey(node.pos)) cache.put(node.pos, aim(node.pos, eyes));
                PlacementAim aim = cache.get(node.pos);
                if (aim != null) {
                    if (!requireAlignment || geometry.aligned(eyes, yaw, pitch, aim)) {
                        aim.pathLength = node.cost;
                        return aim;
                    }
                    if (node.cost < depth) open.add(new PathNode(node.pos, node.cost, 0, true, node.preference));
                }
            }
            if (node.cost >= depth || expanded++ >= 64) continue;
            for (EnumFacing side : EnumFacing.VALUES) {
                BlockPos next = node.pos.offset(side);
                if (visited.contains(next) || !geometry.canPlace(next, obstacles)) continue;
                if (lockedFloor != null && next.getY() >= lockedFloor) continue;
                enqueue(open, next, node.cost + 1, goals, depth, node.preference);
            }
        }
        return null;
    }

    private static void enqueue(PriorityQueue<PathNode> open, BlockPos pos, int cost, List<BlockPos> goals,
                                int depth, double preference) {
        int distance = Integer.MAX_VALUE;
        for (BlockPos goal : goals) {
            distance = Math.min(distance, Math.abs(pos.getX() - goal.getX()) + Math.abs(pos.getY() - goal.getY())
                    + Math.abs(pos.getZ() - goal.getZ()));
        }
        if (cost + distance <= depth) open.add(new PathNode(pos, cost, distance, false, preference));
    }

    PlacementAim plan(EntityPlayerSP player, BooleanSupplier stationary) {
        Vec3 current = player.getPositionVector();
        anchors = geometry.collectAnchors(geometry.eyes(current));
        if (stationary.getAsBoolean()) {
            List<AxisAlignedBB> obstacles = Collections.singletonList(player.getEntityBoundingBox());
            List<BlockPos> starts = geometry.footprint(current, MathHelper.floor_double(current.yCoord) - 1);
            starts.removeIf(pos -> !geometry.canPlace(pos, obstacles));
            return starts.isEmpty() ? null : search(starts, MAX_DEPTH, geometry.eyes(current), obstacles, true, null);
        }
        return planLanding(player, geometry.predict(player));
    }

    private static int predictionLimit(List<Vec3> path) {
        int end = path.size() - 1;
        for (int i = 1; i < path.size(); i++) {
            if (path.get(i).yCoord != path.get(i - 1).yCoord) continue;
            if (path.get(i).yCoord - path.get(end).yCoord <= 1) end = i;
            break;
        }
        return end;
    }

    private PlacementAim planLanding(EntityPlayerSP player, List<Vec3> path) {
        int end = predictionLimit(path);
        Vec3 start = path.get(0);
        Vec3 origin = geometry.eyes(start);
        for (int i = 1; i <= end; i++) {
            Vec3 before = path.get(i - 1);
            Vec3 after = path.get(i);
            for (int y = MathHelper.floor_double(before.yCoord); y > after.yCoord; y--) {
                if (lockedFloor != null && y > lockedFloor) continue;
                if (y < start.yCoord - MAX_DEPTH - 1) return null;
                double t = (before.yCoord - y) / (before.yCoord - after.yCoord);
                Vec3 feet = new Vec3(before.xCoord + (after.xCoord - before.xCoord) * t, y,
                        before.zCoord + (after.zCoord - before.zCoord) * t);
                List<BlockPos> starts = geometry.footprint(feet, y - 1);
                List<AxisAlignedBB> beforeLanding = geometry.obstacles(path, 0, i);
                starts.removeIf(pos -> !geometry.canPlace(pos, beforeLanding));
                if (starts.isEmpty()) continue;
                Vec3 preference = path.get(Math.min(i + 2, path.size() - 1));
                int depth = Math.min(MAX_DEPTH, i);
                PlacementAim aim = search(starts, depth, origin, geometry.obstacles(path, 0, i + 1), true, preference);
                int limit = aim == null ? depth : aim.pathLength - 1;
                if (canWait(path, i, starts, limit, !player.onGround, preference)) return null;
                if (aim != null) {
                    aim.pathIndex = i;
                    return aim;
                }
            }
        }
        return null;
    }

    private boolean canWait(List<Vec3> path, int landing, List<BlockPos> starts, int limit, boolean airborne, Vec3 preference) {
        // Only try a direct placement and the longest chain shorter than the current plan.
        int steps = 1;
        while (steps <= limit && landing - steps >= (airborne ? 2 : 1)) {
            int from = landing - steps;
            if (search(starts, steps, geometry.eyes(path.get(from)), geometry.obstacles(path, from, landing + 1),
                    airborne, preference) != null) return true;
            if (steps == limit) break;
            steps = limit;
        }
        return false;
    }
}
