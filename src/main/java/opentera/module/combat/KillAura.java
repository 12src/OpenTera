package opentera.module.combat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.network.Packet;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import opentera.config.Anchor;
import opentera.config.BooleanOption;
import opentera.config.ColorOption;
import opentera.config.DoubleOption;
import opentera.config.EnumOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.ClientTickStartEvent;
import opentera.event.MouseAction;
import opentera.event.MouseActionEvent;
import opentera.event.PacketSendEvent;
import opentera.event.PlayerRotateEvent;
import opentera.event.RenderWorldEvent;
import opentera.mixin.AccessorNetworkManager;
import opentera.mixin.AccessorPlayerControllerMP;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.player.PacketAction;
import opentera.module.player.PacketOrder;
import opentera.pit.PitEnchantmentType;
import opentera.pit.PitMysticItem;
import opentera.ui.TargetWidget;
import opentera.ui.WidgetUtils;
import opentera.util.ModuleUtils;
import opentera.util.PitUtils;
import opentera.util.RotationUtils;
import opentera.util.TargetUtils;

public final class KillAura implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final TargetUtils targeting;
    private final AttributeSwap attributes;
    private final PacketOrder order;
    private final Displace displace;
    private final HitTickSync sync;
    private IntOption cps;
    private DoubleOption variance;
    private IntOption fov;
    private IntOption switchingFov;
    private DoubleOption swingRange;
    private DoubleOption smoothing;
    private IntOption healthThreshold;
    private IntOption mindAssaultThreshold;
    private BooleanOption requiresHold;
    private EnumOption onRightClick;
    private IntOption autoBlockCps;
    private DoubleOption autoBlockVariance;
    private BooleanOption disableInSpawn;
    private BooleanOption players;
    private BooleanOption hostiles;
    private BooleanOption mobs;
    private BooleanOption botCheck;
    private BooleanOption showEsp;
    private ColorOption boxColor;
    private ColorOption outlineColor;
    private DoubleOption outlineWidth;
    private BooleanOption showHud;
    private BooleanOption showEnchantments;
    private BooleanOption halveHealth;
    private BooleanOption vanillaFont;
    private final Queue<Packet<?>> heldPackets = new ConcurrentLinkedQueue<>();
    private volatile boolean holding;
    private boolean inReach;
    private boolean attackHeld;
    private boolean firstRotation;
    private boolean preparedHit;
    private EntityLivingBase target;
    private int tick;
    private int borrowed;
    private int postponed;

    public KillAura(TargetUtils targeting, AttributeSwap attributes, PacketOrder order, Displace displace, HitTickSync sync) {
        this.targeting = targeting;
        this.attributes = attributes;
        this.order = order;
        this.displace = displace;
        this.sync = sync;
    }

    @Override
    public String getName() {
        return "KillAura";
    }

    @Override
    public Category getCategory() {
        return Category.COMBAT;
    }

    @Override
    public String getDescription() {
        return "Swings at whatever is in front of you without turning the camera";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        cps = general.addInt("CPS", 13, 1, 20, "",
                "How many attacks are sent each second");
        variance = general.addDouble("Variance", 0.3, 0, 1, 1, "",
                "How much the attacks per second drifts from one second to the next");
        fov = general.addInt("FOV", 120, 1, 360, " deg",
                "How far off your crosshair a target may stand");
        switchingFov = general.addInt("Switching FOV", 10, 0, 90, " deg",
                "How far off the current target another one may stand to be hit while the current one is invulnerable");
        swingRange = general.addDouble("Swing Range", 4.0, 3.0, 6.0, 1, " b",
                "How far away a target is still swung at");
        smoothing = general.addDouble("Smoothing", 0.4, 0, 1, 2, "",
                "How much of the turn is spread over later ticks");
        healthThreshold = general.addInt("Health Threshold", 4, 0, 20, " HP",
                "Health below which a target is finished off first");
        mindAssaultThreshold = general.addInt("Mind Assault Threshold", 8, 0, 20, " HP",
                "The same threshold while you are wearing Mind Assault");
        requiresHold = general.addBoolean("Requires Hold", true,
                "Whether the attack key has to be held down");
        onRightClick = general.addEnum("On RightClick", 0, Arrays.asList("Normal", "AutoBlock"),
                "Whether holding right click with a sword stops the aura or keeps attacking while blocking in between");
        autoBlockCps = general.addInt("AutoBlock CPS", 5, 1, 10, "",
                "How many attacks are sent each second while blocking");
        autoBlockVariance = general.addDouble("AutoBlock Variance", 0, 0, 1, 1, "",
                "How much the attacks per second drifts while blocking");
        disableInSpawn = general.addBoolean("Disable In Spawn", true,
                "Whether to stop while inside the Pit spawn");
        ModuleConfigGroup targets = config.getOrCreateGroup("Targets");
        players = targets.addBoolean("Players", true,
                "Whether to swing at other players");
        hostiles = targets.addBoolean("Hostiles", false,
                "Whether to swing at monsters");
        mobs = targets.addBoolean("Mobs", false,
                "Whether to swing at animals, villagers and anything else alive");
        botCheck = targets.addBoolean("Bot Check", true,
                "Whether to skip the NPCs standing around the Pit");
        ModuleConfigGroup esp = config.getOrCreateGroup("ESP");
        showEsp = esp.addBoolean("Show ESP", true,
                "Whether to draw a box around the target");
        boxColor = esp.addColor("Box Color", 0x80FFFFFF,
                "Colour the target is filled with");
        outlineColor = esp.addColor("Outline Color", 0x80FFFFFF,
                "Colour of the edges of the box");
        outlineWidth = esp.addDouble("Outline Width", 2.0, 1, 5.0, 1, " px",
                "How thick the edges of the box are");
        ModuleConfigGroup hud = config.getOrCreateGroup("HUD");
        showHud = hud.addBoolean("Show HUD", true,
                "Whether to show the target's health and mystic enchantments on screen");
        showEnchantments = hud.addBoolean("Show Enchantments", true,
                "Whether to list the mystic enchantments on the target's sword and pants");
        halveHealth = hud.addBoolean("Halve Health", false,
                "Whether the health readout counts hearts rather than half hearts");
        vanillaFont = hud.addBoolean("Vanilla Font", true,
                "Whether to draw the target HUD with Minecraft's own font");
        TargetEsp overlay = new TargetEsp(this, showEsp, boxColor, outlineColor, outlineWidth);
        ModuleUtils.events().register(overlay, RenderWorldEvent.class, overlay::render);
        TargetWidget widget = new TargetWidget(this, showEnchantments, halveHealth, vanillaFont);
        WidgetUtils.register(config, hud, widget, Anchor.BOTTOM_CENTER, 0, -160);
        showHud.observe(value -> {
            if (value) WidgetUtils.show(widget);
            else WidgetUtils.hide(widget);
        });
        if (showHud.get()) WidgetUtils.show(widget);
        ModuleUtils.init(config, false, 0, this::enable, this::disable);
    }

    private void enable() {
        firstRotation = true;
        ModuleUtils.events().register(this, ClientTickStartEvent.class, this::update);
        ModuleUtils.events().register(this, MouseActionEvent.class, this::mouse);
        ModuleUtils.events().register(this, PacketSendEvent.class, -3, this::send);
        ModuleUtils.events().register(this, PlayerRotateEvent.class, this::rotate);
    }

    private void disable() {
        ModuleUtils.events().unregister(this);
        target = null;
        inReach = preparedHit = false;
        postponed = borrowed = 0;
        flush();
    }

    public boolean isAttacking() {
        return target != null;
    }

    public EntityLivingBase target() {
        return target;
    }

    private boolean blocking() {
        ItemStack stack = mc.thePlayer.getHeldItem();
        return onRightClick.get() == 1 && mc.gameSettings.keyBindUseItem.isKeyDown()
                && stack != null && stack.getItem() instanceof ItemSword;
    }

    private boolean allowed() {
        if (!blocking() && (mc.thePlayer.isUsingItem() || mc.gameSettings.keyBindUseItem.isKeyDown())) return false;
        return !(disableInSpawn.get() && PitUtils.inSpawn(mc.thePlayer))
                && !((AccessorPlayerControllerMP) mc.playerController).isHittingBlock() && order.allows(PacketAction.ATTACK);
    }

    private void update(ClientTickStartEvent event) {
        tick++;
        flush();
        holding = mc.thePlayer != null && mc.thePlayer.isUsingItem() && blocking();
    }

    private void send(PacketSendEvent event) {
        if (event.isCancelled() || !holding) return;
        heldPackets.add(event.getPacket());
        event.setCancelled(true);
    }

    private void flush() {
        holding = false;
        NetHandlerPlayClient handler = mc.getNetHandler();
        if (handler == null || !handler.getNetworkManager().isChannelOpen()) {
            heldPackets.clear();
            return;
        }
        Packet<?> packet;
        AccessorNetworkManager manager = (AccessorNetworkManager) handler.getNetworkManager();
        while ((packet = heldPackets.poll()) != null) manager.dispatchPacket(packet, null);
    }

    private void mouse(MouseActionEvent event) {
        if (event.isCancelled()) return;
        if (event.getAction() == MouseAction.USE && !blocking()) return;
        if (target != null || event.getAction() == MouseAction.ATTACK && allowed() && choose() != null) {
            event.setCancelled(true);
        }
    }

    private static boolean immune(EntityLivingBase entity) {
        return entity.hurtResistantTime > entity.maxHurtResistantTime / 2;
    }

    private Vec3 eyePosition() {
        return mc.thePlayer.getPositionVector().addVector(0, mc.thePlayer.getEyeHeight(), 0);
    }

    private EntityLivingBase choose() {
        EntityPlayerSP player = mc.thePlayer;
        float angle = fov.get();
        double range = Math.max(3, swingRange.get());
        Vec3 eyes = eyePosition();
        AxisAlignedBB area = player.getEntityBoundingBox().expand(range, range, range);
        List<EntityLivingBase> candidates = new ArrayList<>();
        for (EntityLivingBase entity : mc.theWorld.getEntitiesWithinAABB(EntityLivingBase.class, area)) {
            if (RotationUtils.distanceSquared(eyes, RotationUtils.hitBox(entity)) < range * range
                    && (RotationUtils.yawDifference(player.getPositionVector(), player.rotationYaw, entity) < angle / 2
                    || RotationUtils.hitBox(entity).expand(0, 9999, 0).isVecInside(eyes))
                    && targeting.canTarget(entity, players.get(), hostiles.get(), mobs.get(), botCheck.get())) {
                candidates.add(entity);
            }
        }
        if (candidates.isEmpty()) return null;
        PitMysticItem pants = PitMysticItem.fromItemStack(player.getEquipmentInSlot(2));
        int threshold = pants != null && pants.hasEnchantment(PitEnchantmentType.P_MIND_ASSAULT)
                ? mindAssaultThreshold.get() : healthThreshold.get();
        Comparator<EntityLivingBase> byYaw = Comparator.comparingDouble(entity ->
                RotationUtils.yawDifference(player.getPositionVector(), player.rotationYaw, entity));
        Vec3 origin = eyePosition();
        List<EntityLivingBase> nearby = candidates.stream()
                .filter(entity -> RotationUtils.distanceSquared(origin, RotationUtils.hitBox(entity)) < 9)
                .collect(Collectors.toList());
        EntityLivingBase best = pick(nearby, threshold, byYaw);
        if (best == null) return pick(candidates, threshold, byYaw);
        float cone = switchingFov.get();
        if (cone <= 0 || !immune(best)) return best;
        Vec3 position = player.getPositionVector();
        Vec3 view = position.addVector(0, player.getEyeHeight(), 0);
        return nearby.stream().filter(entity -> entity != best && !immune(entity))
                .filter(entity -> RotationUtils.angleBetween(position, best, entity) <= cone)
                .min(Comparator.comparingDouble(entity -> RotationUtils.hitBox(entity).isVecInside(view)
                        ? 0 : RotationUtils.angleBetween(position, best, entity))).orElse(best);
    }

    private static EntityLivingBase pick(List<EntityLivingBase> candidates, int threshold,
                                         Comparator<EntityLivingBase> byYaw) {
        return candidates.stream().filter(entity -> entity.getHealth() + entity.getAbsorptionAmount() < threshold)
                .min(byYaw).orElseGet(() -> candidates.stream().min(byYaw).orElse(null));
    }

    private Vec3 aimPoint(EntityLivingBase entity) {
        Vec3 eyes = eyePosition();
        if (RotationUtils.hitBox(entity).isVecInside(eyes)) return eyes.add(mc.thePlayer.getLookVec());
        Vec3 visible = RotationUtils.closestVisiblePoint(entity);
        if (visible == null) return null;
        AxisAlignedBB box = RotationUtils.hitBox(entity);
        double reach = mc.playerController.getBlockReachDistance();
        Vec3 level = eyes.addVector(0, entity.posY - eyes.yCoord, 0);
        double distance = Math.sqrt(RotationUtils.distanceSquared(level, entity.getEntityBoundingBox()));
        double weight = Math.max(reach - distance, 0) / reach;
        AxisAlignedBB column = box.expand(0, 9999, 0);
        Vec3 direction = column.isVecInside(eyes) ? mc.thePlayer.getLookVec() : visible.subtract(eyes).normalize();
        Vec3 exit = RotationUtils.rayExit(eyes, direction, column);
        if (exit == null) return visible;
        Vec3 delta = exit.subtract(visible);
        Vec3 point = visible.addVector(delta.xCoord * weight, 0, delta.zCoord * weight);
        return mc.theWorld.rayTraceBlocks(eyes, point, false, true, false) == null ? point : visible;
    }

    private Vec3 intercept(float yaw, float pitch) {
        double reach = mc.playerController.getBlockReachDistance();
        Vec3 eyes = eyePosition();
        Vec3 direction = RotationUtils.direction(yaw, pitch);
        Vec3 end = eyes.addVector(direction.xCoord * reach, direction.yCoord * reach, direction.zCoord * reach);
        AxisAlignedBB box = RotationUtils.hitBox(target);
        if (box.isVecInside(eyes)) return eyes;
        MovingObjectPosition hit = box.calculateIntercept(eyes, end);
        return hit == null || eyes.distanceTo(hit.hitVec) > 3 ? null : hit.hitVec;
    }

    private boolean click(int rate, double drift) {
        boolean scheduled = attributes.shouldClick(rate, drift, tick, 0);
        if (scheduled && borrowed > 0) {
            borrowed--;
            scheduled = false;
        }
        int due = sync.ticksUntilHit(target);
        if (scheduled && due > 0 && due <= 3) {
            postponed++;
            return false;
        }
        if (scheduled) return true;
        if (postponed > 0 && due <= 0) {
            postponed--;
            return true;
        }
        if (due == 0) {
            for (int i = 1; i <= 3; i++) {
                if (attributes.shouldClick(rate, drift, tick, i)) {
                    borrowed++;
                    return true;
                }
            }
        }
        return false;
    }

    private void rotate(PlayerRotateEvent event) {
        if (!event.isCancelled() && processRotation(event)) return;
        flush();
    }

    private boolean processRotation(PlayerRotateEvent event) {
        float baseYaw = displace.restoreYaw(event.getLastReportedYaw());
        boolean pressed = mc.gameSettings.keyBindAttack.isKeyDown();
        boolean firstPress = firstRotation || requiresHold.get() && pressed && !attackHeld;
        firstRotation = false;
        attackHeld = pressed;
        if (event.isRotated() || requiresHold.get() && !mc.gameSettings.keyBindAttack.isKeyDown()
                || mc.currentScreen != null || !allowed()) {
            target = null;
            inReach = preparedHit = false;
            postponed = borrowed = 0;
            return false;
        }
        EntityLivingBase next = choose();
        Vec3 point = next == null ? null : aimPoint(next);
        if (target != next) inReach = preparedHit = false;
        target = point == null ? null : next;
        if (target == null) return false;

        Vec3 delta = point.subtract(eyePosition());
        float desiredYaw = (float) Math.toDegrees(Math.atan2(delta.zCoord, delta.xCoord)) - 90;
        double horizontal = Math.sqrt(delta.xCoord * delta.xCoord + delta.zCoord * delta.zCoord);
        float desiredPitch = (float) -Math.toDegrees(Math.atan2(delta.yCoord, horizontal));
        float factor = (float) smoothing.get();
        float yawDelta = RotationUtils.smoothDelta(baseYaw, desiredYaw, factor);
        float pitchDelta = RotationUtils.smoothDelta(event.getLastReportedPitch(), desiredPitch, factor);
        boolean rotate = Math.abs(yawDelta) > 1 || Math.abs(pitchDelta) > 1;
        if (pitchDelta != 0 && yawDelta == 0) yawDelta = ThreadLocalRandom.current().nextFloat() * 2 - 1;
        else if (yawDelta != 0 && pitchDelta == 0) pitchDelta = ThreadLocalRandom.current().nextFloat() * 2 - 1;
        float yaw = (rotate ? yawDelta : 0) + baseYaw;
        float pitch = (rotate ? pitchDelta : 0) + event.getLastReportedPitch();

        boolean block = blocking();
        int rate = block ? autoBlockCps.get() : displace.applies(target) ? displace.attacksPerSecond() : cps.get();
        double drift = block ? autoBlockVariance.get() : displace.applies(target) ? displace.clickVariance() : variance.get();
        boolean reachable = RotationUtils.distanceSquared(eyePosition(), RotationUtils.hitBox(target)) < 9;
        boolean immediate = reachable && !inReach || firstPress;
        inReach = reachable;
        boolean prepare = !block && immediate && displace.canTurn(target);
        boolean nextClick = prepare || attributes.shouldClick(rate, drift, tick, 1);
        boolean released = false;
        if (block) {
            released = autoBlock(yaw, pitch, attributes.shouldClick(rate, drift, tick, 0), nextClick);
        } else if (!prepare && (immediate || preparedHit || click(rate, drift))) {
            attack(yaw, pitch);
        }
        preparedHit = prepare;
        event.rotate(nextClick ? displace.turn(target, yaw) : yaw, pitch);
        return released;
    }

    private void attack(float yaw, float pitch) {
        EntityPlayerSP player = mc.thePlayer;
        player.swingItem();
        if (intercept(yaw, pitch) == null) return;
        mc.playerController.attackEntity(player, target);
        if (!immune(target)) target.hurtResistantTime = target.maxHurtResistantTime;
    }

    private boolean autoBlock(float yaw, float pitch, boolean swing, boolean nextClick) {
        EntityPlayerSP player = mc.thePlayer;
        if (player.isUsingItem()) {
            if (!nextClick || !order.allows(PacketAction.RELEASE)) return false;
            mc.playerController.onStoppedUsingItem(player);
            return true;
        }
        if (swing) attack(yaw, pitch);
        Vec3 hit = intercept(yaw, pitch);
        if (hit != null) {
            mc.playerController.isPlayerRightClickingOnEntity(player, target, new MovingObjectPosition(target, hit));
            mc.playerController.interactWithEntitySendPacket(player, target);
        }
        if (order.allows(PacketAction.USE)) mc.playerController.sendUseItem(player, mc.theWorld, player.getHeldItem());
        return false;
    }
}
