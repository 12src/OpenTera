package opentera.module.player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import opentera.config.BooleanOption;
import opentera.config.EnumOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.input.MouseAction;
import opentera.event.input.MouseActionEvent;
import opentera.event.input.MovementInputUpdateEvent;
import opentera.event.player.HeldSlotSyncEvent;
import opentera.event.player.PlayerRotateEvent;
import opentera.game.input.InputUtils;
import opentera.game.input.MoveFix;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.module.pit.swap.ItemSwap;
import org.lwjgl.input.Keyboard;

import static opentera.module.player.PlacementGeometry.*;

public final class Scaffold implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final PlacementGeometry geometry = new PlacementGeometry(mc);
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
        ModuleToggle.register(config, false, 0, this::enable, this::disable);
    }

    private void enable() {
        EventBus.CLIENT.register(this, HeldSlotSyncEvent.class, this::sync);
        EventBus.CLIENT.register(this, MouseActionEvent.class, this::mouse);
        EventBus.CLIENT.register(this, PlayerRotateEvent.class, 1, this::rotate);
        EventBus.CLIENT.register(this, MovementInputUpdateEvent.class, this::move);
    }

    private void disable() {
        EventBus.CLIENT.unregister(this);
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
        BooleanOption enabled = ModuleToggle.enabled(stasis);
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
            if (!hits(geometry.trace(eyes, yaw, pitch), aim.against, aim.side) || turn(yaw, behind) > 90) continue;
            if (angle[0] != from && turn(yaw, from) > budget) continue;
            double score = 1000.0 * geometry.forwardEdges(nextEyes, yaw, pitch, behind, placed, false)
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

    private PlacementAim planPlacement(float behind, float yaw, float pitch) {
        if (!order.allows(PacketAction.PLACE)) return null;
        PlacementPlanner planner = new PlacementPlanner(geometry, behind, yaw, pitch,
                hasRecentTurn ? recentTurn : previousTurn, lockFloor ? floor : null);
        return planner.plan(mc.thePlayer, () -> ModuleToggle.enabled(stasis).get());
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
        PlacementAim aim = planPlacement(behind, yaw, pitch);
        if (aim == null) {
            boolean hold = !telly && (ticksSinceRetarget <= 2
                    || geometry.watchingEdge(geometry.eyes(player.getPositionVector()), yaw, pitch, behind));
            rotateTo(event, hold ? yaw : adjustYaw(behind, yaw, previousTurn), pitch);
            return;
        }
        Vec3 eyes = geometry.eyes(player.getPositionVector());
        boolean aligned = geometry.aligned(eyes, yaw, pitch, aim);
        Vec3 nextEyes = geometry.eyes(geometry.predict(player).get(1));
        if (!aligned) {
            retarget(event, aim, nextEyes);
            return;
        }
        selectRotation(event, aim, eyes, nextEyes, behind);
        if (hasRecentTurn && recentTurn > 2 && Math.abs(recentTurn - previousTurn) < 0.001F) return;

        place(event, player, slot, aim, eyes, yaw, pitch);
    }

    private void place(PlayerRotateEvent event, EntityPlayerSP player, int slot, PlacementAim aim,
                       Vec3 eyes, float yaw, float pitch) {
        boolean steep = steep(aim, pitch);
        if (steep && ticksSinceSprint < 8 && airTicks < 4 && (!player.onGround || aim.pathIndex > 2)) return;
        boolean rapid = steep && steepPlacements.size() >= 2
                && (tick - steepPlacements.get(0)) / (steepPlacements.size() + 1) < 2;
        if (rapid && aim.pathIndex > 2) return;
        MovingObjectPosition hit = geometry.trace(eyes, event.getYaw(), event.getPitch());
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
