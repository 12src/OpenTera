package opentera.module.combat;

import java.util.Arrays;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.network.Packet;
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
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.input.MouseAction;
import opentera.event.input.MouseActionEvent;
import opentera.event.network.PacketSendEvent;
import opentera.event.player.PlayerRotateEvent;
import opentera.event.render.RenderWorldEvent;
import opentera.game.RotationUtils;
import opentera.game.pit.PitUtils;
import opentera.mixin.AccessorNetworkManager;
import opentera.mixin.AccessorPlayerControllerMP;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.module.player.PacketAction;
import opentera.module.player.PacketOrder;
import opentera.ui.WidgetUtils;

public final class KillAura implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final AuraTargets targets;
    private final AttributeSwap attributes;
    private final PacketOrder order;
    private final Displace displace;
    private final HitTickSync sync;
    private IntOption cps;
    private DoubleOption variance;
    private DoubleOption smoothing;
    private BooleanOption requiresHold;
    private EnumOption onRightClick;
    private IntOption autoBlockCps;
    private DoubleOption autoBlockVariance;
    private BooleanOption disableInSpawn;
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
        targets = new AuraTargets(mc, targeting);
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
        targets.configureRange(general);
        smoothing = general.addDouble("Smoothing", 0.4, 0, 1, 2, "",
                "How much of the turn is spread over later ticks");
        targets.configurePriority(general);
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
        targets.configureTypes(config.getOrCreateGroup("Targets"));
        configureDisplay(config);
        ModuleToggle.register(config, false, 0, this::enable, this::disable);
    }

    private void configureDisplay(ModuleConfig config) {
        ModuleConfigGroup esp = config.getOrCreateGroup("ESP");
        BooleanOption showEsp = esp.addBoolean("Show ESP", true,
                "Whether to draw a box around the target");
        ColorOption boxColor = esp.addColor("Box Color", 0x80FFFFFF,
                "Colour the target is filled with");
        ColorOption outlineColor = esp.addColor("Outline Color", 0x80FFFFFF,
                "Colour of the edges of the box");
        DoubleOption outlineWidth = esp.addDouble("Outline Width", 2.0, 1, 5.0, 1, " px",
                "How thick the edges of the box are");
        ModuleConfigGroup hud = config.getOrCreateGroup("HUD");
        BooleanOption showHud = hud.addBoolean("Show HUD", true,
                "Whether to show the target's health and mystic enchantments on screen");
        BooleanOption showEnchantments = hud.addBoolean("Show Enchantments", true,
                "Whether to list the mystic enchantments on the target's sword and pants");
        BooleanOption halveHealth = hud.addBoolean("Halve Health", false,
                "Whether the health readout counts hearts rather than half hearts");
        BooleanOption vanillaFont = hud.addBoolean("Vanilla Font", true,
                "Whether to draw the target HUD with Minecraft's own font");
        TargetEsp overlay = new TargetEsp(this, showEsp, boxColor, outlineColor, outlineWidth);
        EventBus.CLIENT.register(overlay, RenderWorldEvent.class, overlay::render);
        TargetWidget widget = new TargetWidget(this, showEnchantments, halveHealth, vanillaFont);
        WidgetUtils.register(config, hud, widget, Anchor.BOTTOM_CENTER, 0, -160);
        showHud.observe(value -> {
            if (value) WidgetUtils.show(widget);
            else WidgetUtils.hide(widget);
        });
        if (showHud.get()) WidgetUtils.show(widget);
    }

    private void enable() {
        firstRotation = true;
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, this::update);
        EventBus.CLIENT.register(this, MouseActionEvent.class, this::mouse);
        EventBus.CLIENT.register(this, PacketSendEvent.class, -3, this::send);
        EventBus.CLIENT.register(this, PlayerRotateEvent.class, this::rotate);
    }

    private void disable() {
        EventBus.CLIENT.unregister(this);
        clearAttack();
        flush();
    }

    private void clearAttack() {
        target = null;
        inReach = preparedHit = false;
        postponed = borrowed = 0;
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
        if (target != null || event.getAction() == MouseAction.ATTACK && allowed() && targets.choose() != null) {
            event.setCancelled(true);
        }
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
            clearAttack();
            return false;
        }
        EntityLivingBase next = targets.choose();
        Vec3 point = next == null ? null : targets.aimPoint(next);
        if (target != next) inReach = preparedHit = false;
        target = point == null ? null : next;
        if (target == null) return false;

        Vec3 delta = point.subtract(targets.eyePosition());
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

        return applyAttack(event, firstPress, yaw, pitch);
    }

    private boolean applyAttack(PlayerRotateEvent event, boolean firstPress, float yaw, float pitch) {
        boolean block = blocking();
        boolean useDisplace = !block && displace.applies(target);
        int rate = block ? autoBlockCps.get() : useDisplace ? displace.attacksPerSecond() : cps.get();
        double drift = block ? autoBlockVariance.get() : useDisplace ? displace.clickVariance() : variance.get();
        boolean reachable = RotationUtils.distanceSquared(targets.eyePosition(), RotationUtils.hitBox(target)) < 9;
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
        if (targets.intercept(target, yaw, pitch) == null) return;
        mc.playerController.attackEntity(player, target);
        if (!AuraTargets.immune(target)) target.hurtResistantTime = target.maxHurtResistantTime;
    }

    private boolean autoBlock(float yaw, float pitch, boolean swing, boolean nextClick) {
        EntityPlayerSP player = mc.thePlayer;
        if (player.isUsingItem()) {
            if (!nextClick || !order.allows(PacketAction.RELEASE)) return false;
            mc.playerController.onStoppedUsingItem(player);
            return true;
        }
        if (swing) attack(yaw, pitch);
        Vec3 hit = targets.intercept(target, yaw, pitch);
        if (hit != null) {
            mc.playerController.isPlayerRightClickingOnEntity(player, target, new MovingObjectPosition(target, hit));
            mc.playerController.interactWithEntitySendPacket(player, target);
        }
        if (order.allows(PacketAction.USE)) mc.playerController.sendUseItem(player, mc.theWorld, player.getHeldItem());
        return false;
    }
}
