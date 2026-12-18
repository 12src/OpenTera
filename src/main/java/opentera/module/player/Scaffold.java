package opentera.module.player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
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
import opentera.event.WorldUnloadEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.pit.ItemSwap;
import opentera.util.InputUtils;
import opentera.util.ModuleUtils;
import opentera.util.MoveFix;
import opentera.util.RotationUtils;

public final class Scaffold implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ItemSwap items;
    private final PacketOrder order;
    private final Stasis stasis;
    private EnumOption onRightClick;
    private int slot = -1;
    private int floor;
    private int airTicks;
    private int ticksSinceSprint;
    private int ticksSincePlace;
    private int tick;
    private final List<Integer> steepPlacements = new ArrayList<>();
    private boolean bridging;
    private boolean forcedJump;
    private boolean sprintHeld;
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
        ModuleUtils.events().register(this, WorldUnloadEvent.class, event -> reset());
        ModuleUtils.events().register(this, HeldSlotSyncEvent.class, this::sync);
        ModuleUtils.events().register(this, MouseActionEvent.class, this::mouse);
        ModuleUtils.events().register(this, PlayerRotateEvent.class, 1, this::rotate);
        ModuleUtils.events().register(this, MovementInputUpdateEvent.class, this::move);
    }

    private void disable() {
        ModuleUtils.events().unregister(this);
        reset();
    }

    public boolean isBuilding() {
        return slot >= 0;
    }

    private void mouse(MouseActionEvent event) {
        if (isBuilding() && event.getAction() == MouseAction.USE) event.setCancelled(true);
    }

    private void sync(HeldSlotSyncEvent event) {
        if (isBuilding() && mc.currentScreen == null) event.setSlot(slot);
    }

    private void setStasis(boolean requested) {
        BooleanOption enabled = ModuleUtils.enabled(stasis);
        if (enabled == null) return;
        if (requested && !enabled.get()) {
            ownsStasis = true;
            enabled.set(true);
        } else if (!requested && ownsStasis) {
            ownsStasis = false;
            enabled.set(false);
        }
    }

    private void reset() {
        slot = -1;
        bridging = false;
        airTicks = ticksSinceSprint = tick = 0;
        ticksSincePlace = 3;
        steepPlacements.clear();
        if (forcedJump) release(mc.gameSettings.keyBindJump);
        if (sprintHeld) release(mc.gameSettings.keyBindSprint);
        forcedJump = sprintHeld = false;
        setStasis(false);
    }

    private void release(KeyBinding key) {
        KeyBinding.setKeyBindState(key.getKeyCode(), InputUtils.isDown(key.getKeyCode()));
    }

    private void move(MovementInputUpdateEvent event) {
        if (bridging && isBuilding()) {
            if (forcedJump) event.getMovementInput().jump = true;
            KeyBinding.setKeyBindState(mc.gameSettings.keyBindSprint.getKeyCode(), false);
            mc.thePlayer.setSprinting(false);
            sprintHeld = true;
        } else if (sprintHeld) {
            release(mc.gameSettings.keyBindSprint);
            sprintHeld = false;
        }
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

    private MovingObjectPosition trace(Vec3 eyes, float yaw, float pitch) {
        Vec3 look = RotationUtils.direction(yaw, pitch);
        double reach = mc.playerController.getBlockReachDistance();
        return mc.theWorld.rayTraceBlocks(eyes, eyes.addVector(look.xCoord * reach, look.yCoord * reach,
                look.zCoord * reach), false, false, false);
    }

    private PlacementFace face(BlockPos against, EnumFacing side) {
        Vec3 center = new Vec3(against).addVector(0.5 + side.getFrontOffsetX() * 0.5,
                0.5 + side.getFrontOffsetY() * 0.5, 0.5 + side.getFrontOffsetZ() * 0.5);
        List<Vec3> points = new ArrayList<>();
        for (double a : new double[]{0, -1.0 / 3, 1.0 / 3}) {
            for (double b : new double[]{0, -1.0 / 3, 1.0 / 3}) {
                points.add(center.addVector(side.getAxis() == EnumFacing.Axis.X ? 0 : a,
                        side.getAxis() == EnumFacing.Axis.Y ? 0 : b, side.getAxis() == EnumFacing.Axis.Z ? 0 :
                                side.getAxis() == EnumFacing.Axis.X ? a : b));
            }
        }
        return new PlacementFace(against, side, points);
    }

    private PlacementAim aim(BlockPos pos, Vec3 eyes, PlayerRotateEvent event, float behind) {
        if (!mc.theWorld.checkNoEntityCollision(new AxisAlignedBB(pos, pos.add(1, 1, 1)))) return null;
        double best = Double.MAX_VALUE;
        PlacementAim aim = null;
        for (EnumFacing direction : EnumFacing.values()) {
            BlockPos anchor = pos.offset(direction);
            Block block = mc.theWorld.getBlockState(anchor).getBlock();
            if (!block.isFullCube() || block instanceof BlockContainer) continue;
            PlacementFace face = face(anchor, direction.getOpposite());
            for (Vec3 point : face.points) {
                Vec3 delta = point.subtract(eyes);
                float yaw = (float) Math.toDegrees(Math.atan2(-delta.xCoord, delta.zCoord));
                float pitch = (float) -Math.toDegrees(Math.atan2(delta.yCoord, Math.hypot(delta.xCoord, delta.zCoord)));
                float previous = event.getLastReportedYaw();
                yaw = (float) RotationUtils.snap(previous, previous + MathHelper.wrapAngleTo180_float(yaw - previous));
                pitch = (float) RotationUtils.snap(event.getLastReportedPitch(), pitch);
                double score = Math.abs(MathHelper.wrapAngleTo180_float(yaw - behind)) + Math.abs(pitch - event.getPitch());
                if (score >= best) continue;
                MovingObjectPosition hit = trace(eyes, yaw, pitch);
                if (hit == null || !face.against.equals(hit.getBlockPos()) || hit.sideHit != face.side) continue;
                best = score;
                aim = new PlacementAim(face.against, face.side, yaw, pitch);
            }
        }
        return aim;
    }

    private List<AxisAlignedBB> predict(EntityPlayerSP player) {
        List<AxisAlignedBB> path = new ArrayList<>();
        AxisAlignedBB box = player.getEntityBoundingBox();
        path.add(box);
        double vx = player.posX - player.prevPosX;
        double vy = player.motionY;
        double vz = player.posZ - player.prevPosZ;
        double speed = Math.hypot(vx, vz);
        double acceleration = speed == 0 ? 0 : player.jumpMovementFactor / speed;
        double ax = vx * acceleration;
        double az = vz * acceleration;
        for (int step = 0; step < 40; step++) {
            List<AxisAlignedBB> collisions = mc.theWorld.getCollidingBoundingBoxes(player, box.addCoord(vx, vy, vz));
            double dx = vx, dy = vy, dz = vz;
            for (AxisAlignedBB obstacle : collisions) dy = obstacle.calculateYOffset(box, dy);
            box = box.offset(0, dy, 0);
            for (AxisAlignedBB obstacle : collisions) dx = obstacle.calculateXOffset(box, dx);
            box = box.offset(dx, 0, 0);
            for (AxisAlignedBB obstacle : collisions) dz = obstacle.calculateZOffset(box, dz);
            box = box.offset(0, 0, dz);
            path.add(box);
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

    private PlacementAim search(EntityPlayerSP player, PlayerRotateEvent event, float behind) {
        Vec3 eyes = player.getPositionEyes(1);
        PriorityQueue<PathNode> open = new PriorityQueue<>(Comparator.comparingDouble(node ->
                node.cost + node.heuristic + (node.turned ? 1 : 0) + node.bias));
        Set<BlockPos> visited = new HashSet<>();
        List<AxisAlignedBB> path = predict(player);
        int level = floor - 1;
        for (int step = 1; step < path.size(); step++) {
            AxisAlignedBB before = path.get(step - 1);
            AxisAlignedBB after = path.get(step);
            if (after.minY > before.minY || before.minY - after.minY > 8) continue;
            int landing = MathHelper.floor_double(before.minY);
            if (forcedJump) landing = Math.min(landing, floor);
            if (landing < after.minY || landing < floor - 8) continue;
            double fraction = before.minY == after.minY ? 1 : (before.minY - landing) / (before.minY - after.minY);
            AxisAlignedBB feet = before.offset((after.minX - before.minX) * fraction, landing - before.minY,
                    (after.minZ - before.minZ) * fraction);
            level = landing - 1;
            boolean supported = false;
            for (int x = MathHelper.floor_double(feet.minX); x <= MathHelper.floor_double(feet.maxX); x++) {
                for (int z = MathHelper.floor_double(feet.minZ); z <= MathHelper.floor_double(feet.maxZ); z++) {
                    BlockPos pos = new BlockPos(x, level, z);
                    if (!mc.theWorld.getBlockState(pos).getBlock().isReplaceable(mc.theWorld, pos)) {
                        supported = true;
                    } else if (visited.add(pos)) {
                        double bias = Math.hypot(x + 0.5 - player.posX, z + 0.5 - player.posZ) * 0.1;
                        open.add(new PathNode(pos, 1, bias, false, step));
                    }
                }
            }
            if (!supported && !open.isEmpty()) break;
            open.clear();
            visited.clear();
        }
        int examined = 0;
        while (!open.isEmpty() && examined++ < 64) {
            PathNode node = open.remove();
            AxisAlignedBB block = new AxisAlignedBB(node.pos, node.pos.add(1, 1, 1));
            boolean blocked = false;
            for (int i = 0; i < node.bias; i++) {
                if (path.get(i).intersectsWith(block)) {
                    blocked = true;
                    break;
                }
            }
            if (blocked) continue;
            PlacementAim aim = aim(node.pos, eyes, event, behind);
            if (aim != null) {
                aim.pathLength = node.cost;
                aim.pathIndex = (int) node.bias;
                return aim;
            }
            if (node.cost >= Math.min(8, node.bias + 1)) continue;
            for (EnumFacing side : EnumFacing.values()) {
                if (side == EnumFacing.UP) continue;
                BlockPos next = node.pos.offset(side);
                if (!visited.add(next) || !mc.theWorld.getBlockState(next).getBlock().isReplaceable(mc.theWorld, next)) continue;
                open.add(new PathNode(next, node.cost + 1, Math.abs(next.getY() - level),
                        side == EnumFacing.DOWN, node.bias));
            }
        }
        return null;
    }

    private void rotate(PlayerRotateEvent event) {
        if (event.isCancelled() || mc.currentScreen != null) {
            reset();
            return;
        }
        boolean right = mc.gameSettings.keyBindUseItem.isKeyDown();
        slot = blocks();
        if (slot == -1 || right && onRightClick.get() == 2) {
            reset();
            return;
        }
        setStasis(right && onRightClick.get() == 1);
        EntityPlayerSP player = mc.thePlayer;
        if (!bridging || player.onGround) floor = MathHelper.floor_double(player.posY);
        airTicks = player.onGround ? 0 : airTicks + 1;
        bridging = true;
        boolean telly = right && onRightClick.get() == 0;
        tick++;
        ticksSincePlace++;
        ticksSinceSprint = player.isSprinting() ? 0 : ticksSinceSprint + 1;
        boolean jump = telly && !player.isPotionActive(Potion.jump) && (ticksSincePlace > 2 || !player.onGround);
        if (jump != forcedJump) {
            forcedJump = jump;
            if (jump) KeyBinding.setKeyBindState(mc.gameSettings.keyBindJump.getKeyCode(), true);
            else release(mc.gameSettings.keyBindJump);
        }
        if (!order.allows(PacketAction.PLACE)) return;
        float behind = MoveFix.movementYaw(player.rotationYaw, player.moveForward, player.moveStrafing) + 180;
        PlacementAim aim = search(player, event, behind);
        if (aim == null) return;
        float turn = MathHelper.wrapAngleTo180_float(aim.yaw - event.getLastReportedYaw());
        if (ticksSincePlace <= 2 && Math.abs(turn) > 85) {
            event.rotate(event.getLastReportedYaw() + Math.copySign(85, turn), aim.pitch);
            event.setCancelled(true);
            return;
        }
        event.rotate(aim.yaw, aim.pitch);
        event.setCancelled(true);
        MovingObjectPosition hit = trace(player.getPositionEyes(1), event.getYaw(), event.getPitch());
        if (hit == null || !aim.against.equals(hit.getBlockPos()) || hit.sideHit != aim.side) return;
        boolean steep = aim.side.getAxis() != EnumFacing.Axis.Y && Math.abs(event.getPitch()) > 70;
        if (steep && ticksSinceSprint < 8 && airTicks < 4 && (!player.onGround || aim.pathIndex > 2)) return;
        boolean rapid = steep && steepPlacements.size() >= 2
                && (tick - steepPlacements.get(0)) / (steepPlacements.size() + 1) < 2;
        if (rapid && aim.pathIndex > 2 && aim.pathLength < aim.pathIndex) return;
        InventoryPlayer inventory = player.inventory;
        int held = inventory.currentItem;
        ItemStack stack = inventory.mainInventory[slot];
        inventory.currentItem = slot;
        try {
            if (mc.playerController.onPlayerRightClick(player, mc.theWorld, stack, aim.against, aim.side, hit.hitVec)) {
                ticksSincePlace = 0;
                if (steep) {
                    steepPlacements.add(tick);
                    if (rapid && steepPlacements.size() > 2 || steepPlacements.size() > 20) steepPlacements.clear();
                }
                player.swingItem();
                if (stack.stackSize <= 0) inventory.mainInventory[slot] = null;
            }
        } finally {
            inventory.currentItem = held;
        }
    }
}
