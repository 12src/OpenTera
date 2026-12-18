package opentera.module.player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import opentera.config.BooleanOption;
import opentera.config.EnumOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.HeldSlotSyncEvent;
import opentera.event.MouseAction;
import opentera.event.MouseActionEvent;
import opentera.event.MovementInputUpdateEvent;
import opentera.event.PlayerRotateEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.pit.ItemSwap;
import opentera.util.InputUtils;
import opentera.util.ModuleUtils;
import opentera.util.MoveFix;
import opentera.util.RotationUtils;
import org.lwjgl.input.Keyboard;

public final class Scaffold implements Module {
    private static final int PREDICTION_TICKS = 40;
    private static final int MAX_DEPTH = 8;
    private static final int[] FACE_SAMPLES = {4, 0, 2, 6, 8};
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ItemSwap items;
    private final PacketOrder order;
    private final Stasis stasis;
    private EnumOption onRightClick;
    private int syncedSlot = -1;
    private boolean telly;
    private boolean lockFloor;
    private int ticksSinceRetarget;
    private final float[] turns = new float[7];
    private float placementYaw;
    private float pendingTurn;
    private boolean rotatedLastTick;
    private float recentTurn;
    private boolean hasRecentTurn;
    private float previousTurn;
    private int floor;
    private int airTicks;
    private int ticksSinceSprint;
    private int ticksSincePlace = 3;
    private int tick;
    private final List<Integer> steepPlacements = new ArrayList<>();
    private boolean bridging;
    private boolean forcedJump;
    private boolean sprintSuppressed;
    private boolean ownsStasis;

    public Scaffold(ItemSwap items, PacketOrder order, Stasis stasis) {
        this.items = items;
        this.order = order;
        this.stasis = stasis;
    }

    @Override
    public String getName() {
        return "Scaffold";
    }

    @Override
    public Category getCategory() {
        return Category.PLAYER;
    }

    @Override
    public String getDescription() {
        return "Places blocks under where you are about to step, looking behind you so the placement stays visible";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        onRightClick = general.addEnum("On Right Click", 1, Arrays.asList("Telly", "Stasis", "Disabled"),
                "What holding right click does while bridging");
        ModuleUtils.init(config, false, 0, this::enable, this::disable);
    }

    private void enable() {
        ModuleUtils.events().register(this, HeldSlotSyncEvent.class, this::sync);
        ModuleUtils.events().register(this, MouseActionEvent.class, this::mouse);
        ModuleUtils.events().register(this, PlayerRotateEvent.class, 1, this::rotate);
        ModuleUtils.events().register(this, MovementInputUpdateEvent.class, this::move);
    }

    private void disable() {
        ModuleUtils.events().unregister(this);
        bridging = false;
        updateTelly(false);
        setStasis(false);
        suppressSprint(false);
    }

    public boolean isBuilding() {
        return bridging;
    }

    private void mouse(MouseActionEvent event) {
        if (isBuilding() && event.getAction() == MouseAction.USE) event.setCancelled(true);
    }

    private void sync(HeldSlotSyncEvent event) {
        if (mc.currentScreen != null && syncedSlot != -1) {
            event.setSlot(syncedSlot);
            return;
        }
        int slot = blocks();
        if (slot != -1) event.setSlot(slot);
        syncedSlot = event.getSlot();
    }

    private void setStasis(boolean requested) {
        BooleanOption enabled = ModuleUtils.enabled(stasis);
        if (requested == ownsStasis || requested && enabled.get()) return;
        ownsStasis = requested;
        enabled.set(requested);
    }

    private void suppressSprint(boolean suppress) {
        if (suppress == sprintSuppressed) return;
        sprintSuppressed = suppress;
        int code = mc.gameSettings.keyBindSprint.getKeyCode();
        KeyBinding.setKeyBindState(code, !suppress && InputUtils.isDown(code));
    }

    private void move(MovementInputUpdateEvent event) {
        boolean suppress = bridging && !telly;
        suppressSprint(suppress);
        if (!suppress) return;
        KeyBinding.setKeyBindState(mc.gameSettings.keyBindSprint.getKeyCode(), false);
        mc.thePlayer.setSprinting(false);
    }

    private int blocks() {
        InventoryPlayer inventory = mc.thePlayer.inventory;
        int held = inventory.currentItem;
        if (items.blockCount(held) > 0) return held;
        for (int i = 8; i >= 0; i--) {
            if (items.blockCount(i) <= 0) continue;
            ItemBlock item = (ItemBlock) inventory.mainInventory[i].getItem();
            if (item.getBlock().isFullCube()) return i;
        }
        return -1;
    }

    private static Vec3 rayEnd(Vec3 eyes, Vec3 look, double reach) {
        return eyes.addVector(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach);
    }

    private MovingObjectPosition trace(Vec3 eyes, float yaw, float pitch) {
        double reach = mc.playerController.getBlockReachDistance();
        Vec3 look = RotationUtils.direction(yaw, pitch);
        return mc.theWorld.rayTraceBlocks(eyes, rayEnd(eyes, look, reach), false, false, false);
    }

    private static boolean hits(MovingObjectPosition hit, BlockPos against, EnumFacing side) {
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

    private static List<Vec3> points(BlockPos pos, EnumFacing side) {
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

    private static float yaw(Vec3 eyes, Vec3 point) {
        Vec3 delta = point.subtract(eyes);
        return (float) Math.toDegrees(Math.atan2(delta.zCoord, delta.xCoord)) - 90;
    }

    private static float pitch(Vec3 eyes, Vec3 point) {
        Vec3 delta = point.subtract(eyes);
        double horizontal = Math.sqrt(delta.xCoord * delta.xCoord + delta.zCoord * delta.zCoord);
        return (float) -Math.toDegrees(Math.atan2(delta.yCoord, horizontal));
    }

    private static float turn(float yaw, float from) {
        return Math.abs(MathHelper.wrapAngleTo180_float(yaw - from));
    }

    private static float snappedYaw(float yaw, float from) {
        return (float) RotationUtils.snap(from, MathHelper.wrapAngleTo180_float(yaw - from) + from);
    }

    private static float adjustYaw(float yaw, float from, float lastTurn) {
        float delta = Math.abs(snappedYaw(yaw, from) - from);
        return delta > 2 && Math.abs(delta - lastTurn) < 0.001F ? yaw + 0.5F : yaw;
    }

    private static float snappedPitch(float pitch, float from) {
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

    private boolean aligned(Vec3 eyes, float yaw, float pitch, PlacementAim aim) {
        return crosses(eyes, yaw, pitch, aim.against, 0)
                && crosses(eyes, yaw, pitch, aim.against.offset(aim.side), 0.1);
    }

    private int forwardEdges(Vec3 eyes, float yaw, float pitch, float behind, BlockPos pos, boolean checkSpace) {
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

    private boolean watchingEdge(Vec3 eyes, float yaw, float pitch, float behind) {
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

    private List<Vec3> predict(EntityPlayerSP player) {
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

    private Vec3 eyes(Vec3 feet) {
        return feet.addVector(0, mc.thePlayer.getEyeHeight(), 0);
    }

    private List<BlockPos> footprint(Vec3 feet, int y) {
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

    private List<AxisAlignedBB> obstacles(List<Vec3> path, int from, int to) {
        EntityPlayerSP player = mc.thePlayer;
        AxisAlignedBB box = player.getEntityBoundingBox();
        List<AxisAlignedBB> obstacles = new ArrayList<>(to - from);
        for (int i = from; i < to; i++) {
            Vec3 pos = path.get(i);
            obstacles.add(box.offset(pos.xCoord - player.posX, pos.yCoord - player.posY, pos.zCoord - player.posZ));
        }
        return obstacles;
    }

    private boolean canPlace(BlockPos pos, List<AxisAlignedBB> obstacles) {
        if (!replaceable(pos)) return false;
        AxisAlignedBB block = box(pos);
        for (AxisAlignedBB obstacle : obstacles) {
            if (obstacle.intersectsWith(block)) return false;
        }
        return true;
    }

    private final class Planner {
        private final float behind;
        private final float yaw;
        private final float pitch;
        private final float lastTurn;
        private final List<BlockPos> anchors = new ArrayList<>();
        private final Map<Vec3, List<BlockPos>> destinations = new HashMap<>();
        private final Map<Vec3, Map<BlockPos, PlacementAim>> aims = new HashMap<>();

        Planner(float behind, float yaw, float pitch) {
            this.behind = behind;
            this.yaw = yaw;
            this.pitch = pitch;
            lastTurn = hasRecentTurn ? recentTurn : previousTurn;
        }

        private void collectAnchors(Vec3 eyes) {
            int radius = (int) Math.ceil(mc.playerController.getBlockReachDistance()) + 4;
            BlockPos origin = new BlockPos(eyes);
            for (BlockPos pos : BlockPos.getAllInBox(origin.add(-radius, -radius, -radius),
                    origin.add(radius, radius, radius))) {
                if (solid(pos)) anchors.add(pos);
            }
        }

        private List<BlockPos> reachable(Vec3 eyes) {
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

        private PlacementAim aim(BlockPos pos, Vec3 eyes) {
            if (!mc.theWorld.checkNoEntityCollision(box(pos))) return null;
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
                MovingObjectPosition hit = trace(eyes, snappedYaw(aim.yaw, yaw), snappedPitch(aim.pitch, pitch));
                if (hits(hit, aim.against, aim.side)) return aim;
            }
            return null;
        }

        private PlacementAim search(List<BlockPos> starts, int depth, Vec3 eyes, List<AxisAlignedBB> obstacles,
                                    boolean requireAlignment, Vec3 preference) {
            Map<BlockPos, PlacementAim> cache = aims.computeIfAbsent(eyes, key -> new HashMap<>());
            List<BlockPos> goals = destinations.computeIfAbsent(eyes, this::reachable);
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
                        if (!requireAlignment || aligned(eyes, yaw, pitch, aim)) {
                            aim.pathLength = node.cost;
                            return aim;
                        }
                        if (node.cost < depth) open.add(new PathNode(node.pos, node.cost, 0, true, node.preference));
                    }
                }
                if (node.cost >= depth || expanded++ >= 64) continue;
                for (EnumFacing side : EnumFacing.VALUES) {
                    BlockPos next = node.pos.offset(side);
                    if (visited.contains(next) || !canPlace(next, obstacles)) continue;
                    if (lockFloor && next.getY() >= floor) continue;
                    enqueue(open, next, node.cost + 1, goals, depth, node.preference);
                }
            }
            return null;
        }

        private PlacementAim plan() {
            EntityPlayerSP player = mc.thePlayer;
            Vec3 current = player.getPositionVector();
            collectAnchors(eyes(current));
            if (ModuleUtils.enabled(stasis).get()) {
                List<AxisAlignedBB> obstacles = Collections.singletonList(player.getEntityBoundingBox());
                List<BlockPos> starts = footprint(current, MathHelper.floor_double(current.yCoord) - 1);
                starts.removeIf(pos -> !canPlace(pos, obstacles));
                return starts.isEmpty() ? null : search(starts, MAX_DEPTH, eyes(current), obstacles, true, null);
            }
            List<Vec3> path = predict(player);
            int end = path.size() - 1;
            for (int i = 1; i < path.size(); i++) {
                if (path.get(i).yCoord != path.get(i - 1).yCoord) continue;
                if (path.get(i).yCoord - path.get(end).yCoord <= 1) end = i;
                break;
            }
            Vec3 start = path.get(0);
            Vec3 origin = eyes(start);
            for (int i = 1; i <= end; i++) {
                Vec3 before = path.get(i - 1);
                Vec3 after = path.get(i);
                for (int y = MathHelper.floor_double(before.yCoord); y > after.yCoord; y--) {
                    if (lockFloor && y > floor) continue;
                    if (y < start.yCoord - MAX_DEPTH - 1) return null;
                    double t = (before.yCoord - y) / (before.yCoord - after.yCoord);
                    Vec3 feet = new Vec3(before.xCoord + (after.xCoord - before.xCoord) * t, y,
                            before.zCoord + (after.zCoord - before.zCoord) * t);
                    List<BlockPos> starts = footprint(feet, y - 1);
                    List<AxisAlignedBB> beforeLanding = obstacles(path, 0, i);
                    starts.removeIf(pos -> !canPlace(pos, beforeLanding));
                    if (starts.isEmpty()) continue;
                    Vec3 preference = path.get(Math.min(i + 2, path.size() - 1));
                    int depth = Math.min(MAX_DEPTH, i);
                    PlacementAim aim = search(starts, depth, origin, obstacles(path, 0, i + 1), true, preference);
                    int limit = aim == null ? depth : aim.pathLength - 1;
                    boolean airborne = !player.onGround;
                    // Wait if a direct placement or a shorter chain is possible from a later eye position.
                    int steps = 1;
                    while (steps <= limit && i - steps >= (airborne ? 2 : 1)) {
                        int from = i - steps;
                        if (search(starts, steps, eyes(path.get(from)), obstacles(path, from, i + 1),
                                airborne, preference) != null) return null;
                        if (steps == limit) break;
                        steps = limit;
                    }
                    if (aim != null) {
                        aim.pathIndex = i;
                        return aim;
                    }
                }
            }
            return null;
        }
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

    private void updateTelly(boolean active) {
        EntityPlayerSP player = mc.thePlayer;
        if (active && (!lockFloor || player.onGround)) floor = MathHelper.floor_double(player.posY);
        telly = active;
        lockFloor = active || lockFloor && !player.onGround;
        boolean jump = active && !player.isPotionActive(Potion.jump) && (ticksSincePlace > 2 || !player.onGround);
        if (jump == forcedJump) return;
        forcedJump = jump;
        int code = mc.gameSettings.keyBindJump.getKeyCode();
        KeyBinding.setKeyBindState(code, jump || Keyboard.isKeyDown(code));
    }

    private float behind() {
        GameSettings settings = mc.gameSettings;
        int forward = (settings.keyBindForward.isKeyDown() ? 1 : 0) - (settings.keyBindBack.isKeyDown() ? 1 : 0);
        int strafe = (settings.keyBindLeft.isKeyDown() ? 1 : 0) - (settings.keyBindRight.isKeyDown() ? 1 : 0);
        float yaw = mc.thePlayer.rotationYaw;
        if (forward != 0 || strafe != 0) yaw = MoveFix.movementYaw(yaw, forward, strafe);
        return MathHelper.wrapAngleTo180_float(yaw + 180);
    }

    private void rememberTurn(PlayerRotateEvent event) {
        if (event.getYaw() == event.getLastReportedYaw() && event.getPitch() == event.getLastReportedPitch()) return;
        pendingTurn = Math.abs(event.getYaw() - event.getLastReportedYaw());
        rotatedLastTick = true;
    }

    private void rotateTo(PlayerRotateEvent event, float yaw, float pitch) {
        event.rotate(yaw, pitch);
        if (ticksSincePlace <= 2) {
            float delta = MathHelper.wrapAngleTo180_float(event.getYaw() - placementYaw);
            if (Math.abs(delta) > 85) event.rotate(placementYaw + Math.signum(delta) * 85, event.getPitch());
        }
        rememberTurn(event);
    }

    private void retarget(PlayerRotateEvent event, PlacementAim aim, Vec3 nextEyes) {
        float from = event.getLastReportedYaw();
        float best = Float.MAX_VALUE;
        float targetYaw = 0;
        float targetPitch = 0;
        for (Vec3 point : points(aim.against, aim.side)) {
            float yaw = yaw(nextEyes, point);
            float pitch = pitch(nextEyes, point);
            float change = turn(yaw, from) + Math.abs(pitch - event.getLastReportedPitch());
            if (change >= best) continue;
            targetYaw = yaw;
            targetPitch = pitch;
            best = change;
        }
        rotateTo(event, adjustYaw(targetYaw, from, previousTurn), targetPitch);
        ticksSinceRetarget = 0;
    }

    private void selectRotation(PlayerRotateEvent event, PlacementAim aim, Vec3 eyes, Vec3 nextEyes, float behind) {
        float from = event.getLastReportedYaw();
        float fromPitch = event.getLastReportedPitch();
        List<float[]> angles = new ArrayList<>();
        angles.add(new float[]{from, fromPitch});
        angles.add(new float[]{aim.yaw, aim.pitch});
        for (Vec3 point : points(aim.against, aim.side)) {
            angles.add(new float[]{yaw(eyes, point), pitch(eyes, point)});
        }
        float budget = 80;
        for (float delta : turns) budget -= delta;
        float bestYaw = aim.yaw;
        float bestPitch = aim.pitch;
        double best = -Double.MAX_VALUE;
        BlockPos placed = aim.against.offset(aim.side);
        for (float[] angle : angles) {
            float yaw = snappedYaw(adjustYaw(angle[0], from, hasRecentTurn ? recentTurn : previousTurn), from);
            float pitch = snappedPitch(angle[1], fromPitch);
            if (!hits(trace(eyes, yaw, pitch), aim.against, aim.side) || turn(yaw, behind) > 90) continue;
            if (angle[0] != from && turn(yaw, from) > budget) continue;
            double score = 1000.0 * forwardEdges(nextEyes, yaw, pitch, behind, placed, false)
                    - (turn(yaw, from) + Math.abs(pitch - fromPitch));
            if (score <= best) continue;
            best = score;
            bestYaw = yaw;
            bestPitch = pitch;
        }
        rotateTo(event, bestYaw, bestPitch);
    }

    private boolean steep(PlacementAim aim, float pitch) {
        BlockPos placed = aim.against.offset(aim.side);
        double height = mc.thePlayer.prevPosY - placed.getY();
        return aim.side.getAxis() != EnumFacing.Axis.Y && height >= 1 && height < 2
                && mc.thePlayer.getPositionVector().distanceTo(new Vec3(placed)) < 2 && Math.abs(pitch) > 70;
    }

    private void rotate(PlayerRotateEvent event) {
        setStasis(onRightClick.get() == 1 && mc.gameSettings.keyBindUseItem.isKeyDown());
        EntityPlayerSP player = mc.thePlayer;
        ticksSinceSprint = player.isSprinting() ? 0 : ticksSinceSprint + 1;
        ticksSinceRetarget++;
        ticksSincePlace++;
        tick++;
        turns[tick % turns.length] = 0;
        airTicks = player.onGround ? 0 : airTicks + 1;
        if (event.isCancelled() || event.isRotated()) return;
        if (rotatedLastTick) {
            recentTurn = pendingTurn;
            hasRecentTurn = true;
            rotatedLastTick = false;
        }
        int slot = blocks();
        bridging = slot != -1 && mc.currentScreen == null;
        updateTelly(bridging && onRightClick.get() == 0 && mc.gameSettings.keyBindUseItem.isKeyDown());
        if (!bridging || forcedJump && player.onGround) {
            rememberTurn(event);
            return;
        }

        float behind = behind();
        float yaw = event.getLastReportedYaw();
        float pitch = event.getLastReportedPitch();
        PlacementAim aim = order.allows(PacketAction.PLACE) ? new Planner(behind, yaw, pitch).plan() : null;
        if (aim == null) {
            boolean hold = !telly && (ticksSinceRetarget <= 2
                    || watchingEdge(eyes(player.getPositionVector()), yaw, pitch, behind));
            rotateTo(event, hold ? yaw : adjustYaw(behind, yaw, previousTurn), pitch);
            return;
        }
        Vec3 eyes = eyes(player.getPositionVector());
        boolean aligned = aligned(eyes, yaw, pitch, aim);
        Vec3 nextEyes = eyes(predict(player).get(1));
        if (!aligned) {
            retarget(event, aim, nextEyes);
            return;
        }
        selectRotation(event, aim, eyes, nextEyes, behind);
        if (hasRecentTurn && recentTurn > 2 && Math.abs(recentTurn - previousTurn) < 0.001F) return;

        boolean steep = steep(aim, pitch);
        if (steep && ticksSinceSprint < 8 && airTicks < 4 && (!player.onGround || aim.pathIndex > 2)) return;
        boolean rapid = steep && steepPlacements.size() >= 2
                && (tick - steepPlacements.get(0)) / (steepPlacements.size() + 1) < 2;
        if (rapid && aim.pathIndex > 2) return;
        MovingObjectPosition hit = trace(eyes, event.getYaw(), event.getPitch());
        if (!hits(hit, aim.against, aim.side)) return;
        InventoryPlayer inventory = player.inventory;
        ItemStack stack = inventory.mainInventory[slot];
        int held = inventory.currentItem;
        inventory.currentItem = slot;
        boolean placed = mc.playerController.onPlayerRightClick(player, mc.theWorld, stack,
                aim.against, aim.side, hit.hitVec);
        mc.thePlayer.inventory.currentItem = held;
        if (!placed) return;
        mc.thePlayer.swingItem();
        if (stack.stackSize == 0) mc.thePlayer.inventory.mainInventory[slot] = null;
        ticksSincePlace = 0;
        if (steep) {
            steepPlacements.add(tick);
            if (!rapid && steepPlacements.size() > 2 || steepPlacements.size() > 20) steepPlacements.clear();
        }
        placementYaw = yaw;
        turns[tick % turns.length] = turn(event.getYaw(), yaw);
        if (hasRecentTurn) previousTurn = recentTurn;
        hasRecentTurn = false;
    }
}
