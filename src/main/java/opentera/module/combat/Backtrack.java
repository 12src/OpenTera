package opentera.module.combat;

import java.util.Comparator;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.FutureTask;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S0BPacketAnimation;
import net.minecraft.network.play.server.S14PacketEntity;
import net.minecraft.network.play.server.S18PacketEntityTeleport;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import opentera.config.BooleanOption;
import opentera.config.ColorOption;
import opentera.config.DoubleOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.network.PacketReceiveEvent;
import opentera.event.player.AttackEntityEvent;
import opentera.event.player.PlayerTickStartEvent;
import opentera.event.render.RenderWorldEvent;
import opentera.game.RotationUtils;
import opentera.game.pit.PitUtils;
import opentera.mixin.AccessorMinecraft;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.module.player.Blink;
import opentera.render.WorldRenderUtils;

public final class Backtrack implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final TargetUtils targeting;
    private final KillAura aura;
    private IntOption delay;
    private BooleanOption releaseOnHit;
    private BooleanOption disableInSpawn;
    private BooleanOption players;
    private BooleanOption hostiles;
    private BooleanOption mobs;
    private BooleanOption botCheck;
    private BooleanOption showEsp;
    private ColorOption boxColor;
    private ColorOption outlineColor;
    private DoubleOption outlineWidth;
    private final Queue<Packet<?>> pending = new ConcurrentLinkedQueue<>();
    private final Blink blink;
    private volatile EntityLivingBase target;
    private EntityLivingBase attacked;
    private long lastAttack;
    private volatile Vec3 server;
    private Vec3 previous;
    private Vec3 current;
    private volatile int steps;
    private volatile int held;
    private volatile boolean exhausted;
    private volatile boolean holding;

    public Backtrack(TargetUtils targeting, KillAura aura, Blink blink) {
        this.blink = blink;
        this.targeting = targeting;
        this.aura = aura;
    }

    @Override
    public String getName() {
        return "Backtrack";
    }

    @Override
    public Category getCategory() {
        return Category.COMBAT;
    }

    @Override
    public String getDescription() {
        return "Holds back a target's movement packets so they stay hittable where they were";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        delay = general.addInt("Delay", 3, 1, 17, " t",
                "How many ticks packets are held at most");
        releaseOnHit = general.addBoolean("Release On Hit", true,
                "Whether to release the held packets as soon as the target takes a hit");
        disableInSpawn = general.addBoolean("Disable In Spawn", true,
                "Whether to stop while inside the Pit spawn");
        ModuleConfigGroup targets = config.getOrCreateGroup("Targets");
        players = targets.addBoolean("Players", true,
                "Whether to track other players");
        hostiles = targets.addBoolean("Hostiles", false,
                "Whether to track monsters");
        mobs = targets.addBoolean("Mobs", false,
                "Whether to track animals, villagers and anything else alive");
        botCheck = targets.addBoolean("Bot Check", true,
                "Whether to skip the NPCs standing around the Pit");
        ModuleConfigGroup esp = config.getOrCreateGroup("ESP");
        showEsp = esp.addBoolean("Show ESP", true,
                "Whether to draw a box where the target really is");
        boxColor = esp.addColor("Box Color", 0x80FF3C3C,
                "Colour the real position is filled with");
        outlineColor = esp.addColor("Outline Color", 0x80FF3C3C,
                "Colour of the edges of the box");
        outlineWidth = esp.addDouble("Outline Width", 2.0, 1, 5.0, 1, " px",
                "How thick the edges of the box are");
        ModuleToggle.register(config, false, 0, this::enable, this::disable);
    }

    private void enable() {
        EventBus.CLIENT.register(this, AttackEntityEvent.class, this::attack);
        EventBus.CLIENT.register(this, PacketReceiveEvent.class, -1, this::receive);
        EventBus.CLIENT.register(this, PlayerTickStartEvent.class, this::tick);
        EventBus.CLIENT.register(this, RenderWorldEvent.class, this::render);
    }

    private void disable() {
        EventBus.CLIENT.unregister(this);
        release();
        target = null;
        clearPosition();
        attacked = null;
        lastAttack = 0;
        exhausted = false;
    }

    private void attack(AttackEntityEvent event) {
        if (event.isCancelled() || !(event.getTarget() instanceof EntityLivingBase)) return;
        attacked = (EntityLivingBase) event.getTarget();
        lastAttack = System.currentTimeMillis();
    }

    private EntityLivingBase resolve() {
        EntityLivingBase selected = aura.target();
        if (selected != null) return selected;
        EntityPlayerSP player = mc.thePlayer;
        double reach = mc.playerController.getBlockReachDistance();
        if (attacked != null && !attacked.isDead
                && System.currentTimeMillis() - lastAttack <= 3000 && player.getDistanceToEntity(attacked) <= reach * 2) {
            return attacked;
        }
        return mc.theWorld.getEntitiesWithinAABB(EntityLivingBase.class,
                player.getEntityBoundingBox().expand(reach, reach, reach)).stream()
                .filter(e -> player.getDistanceToEntity(e) <= reach)
                .filter(e -> targeting.canTarget(e, players.get(), hostiles.get(), mobs.get(), botCheck.get()))
                .min(Comparator.comparingDouble(e -> RotationUtils.yawDifference(player.getPositionVector(),
                        player.rotationYaw, e))).orElse(null);
    }

    private boolean inReach(AxisAlignedBB box) {
        Vec3 eyes = mc.thePlayer.getPositionVector().addVector(0, mc.thePlayer.getEyeHeight(), 0);
        return RotationUtils.distanceSquared(eyes, box) < 9;
    }

    private boolean canHold() {
        EntityLivingBase entity = target;
        Vec3 pos = server;
        if (entity == null || entity.isDead || pos == null || mc.thePlayer == null) return false;
        if (held >= delay.get() || exhausted || disableInSpawn.get() && PitUtils.inSpawn(mc.thePlayer)) return false;
        AxisAlignedBB box = RotationUtils.hitBox(entity);
        return inReach(box) && !inReach(box.offset(pos.xCoord - entity.posX, pos.yCoord - entity.posY, pos.zCoord - entity.posZ));
    }

    private boolean shouldRelease(Packet<?> packet) {
        if (!(packet instanceof S0BPacketAnimation)) return false;
        S0BPacketAnimation animation = (S0BPacketAnimation) packet;
        if (animation.getAnimationType() != 1) return false;
        Entity hit = mc.theWorld.getEntityByID(animation.getEntityID());
        return hit == mc.thePlayer || releaseOnHit.get() && hit == target;
    }

    private void receive(PacketReceiveEvent event) {
        if (event.isCancelled() || mc.thePlayer == null || mc.theWorld == null) return;
        Packet<?> packet = event.getPacket();
        if (target != null) updatePosition(packet);
        if (shouldRelease(packet)) release();
        synchronized (pending) {
            if (!holding && !canHold()) return;
            holding = true;
            pending.add(packet);
            event.setCancelled(true);
        }
    }

    private static Vec3 serverPosition(EntityLivingBase entity) {
        return new Vec3(entity.serverPosX / 32.0, entity.serverPosY / 32.0, entity.serverPosZ / 32.0);
    }

    private void updatePosition(Packet<?> packet) {
        EntityLivingBase entity = target;
        if (packet instanceof S14PacketEntity) {
            S14PacketEntity move = (S14PacketEntity) packet;
            if (move.getEntity(mc.theWorld) != entity) return;
            Vec3 base = server == null ? serverPosition(entity) : server;
            server = base.addVector(move.func_149062_c() / 32.0, move.func_149061_d() / 32.0,
                    move.func_149064_e() / 32.0);
            steps = 3;
        } else if (packet instanceof S18PacketEntityTeleport) {
            S18PacketEntityTeleport move = (S18PacketEntityTeleport) packet;
            if (move.getEntityId() != entity.getEntityId()) return;
            server = new Vec3(move.getX() / 32.0, move.getY() / 32.0, move.getZ() / 32.0);
            steps = 3;
        }
    }

    @SuppressWarnings("unchecked")
    private void release() {
        synchronized (pending) {
            if (held >= delay.get()) exhausted = true;
            held = 0;
            holding = false;
            if (mc.getNetHandler() == null || !mc.getNetHandler().getNetworkManager().isChannelOpen()) {
                pending.clear();
                return;
            }
            Queue<FutureTask<?>> tasks = ((AccessorMinecraft) mc).getScheduledTasks();
            Packet<?> next;
            while ((next = pending.poll()) != null) {
                Packet<NetHandlerPlayClient> packet = (Packet<NetHandlerPlayClient>) next;
                synchronized (tasks) {
                    tasks.add(new FutureTask<>(() -> packet.processPacket(mc.getNetHandler()), null));
                }
            }
        }
    }

    private void clearPosition() {
        server = null;
        previous = null;
        current = null;
    }

    private void tick(PlayerTickStartEvent event) {
        EntityLivingBase next = resolve();
        if (next != target || ModuleToggle.enabled(blink).get()) {
            release();
            exhausted = false;
            clearPosition();
        }
        target = next;
        if (next == null) return;
        if (mc.thePlayer.getDistanceToEntity(next) <= mc.playerController.getBlockReachDistance()) exhausted = false;
        if (server == null) server = serverPosition(next);
        previous = current == null ? server : current;
        current = steps > 0 ? interpolate(previous, server, 1.0 / steps--) : server;
        if (!pending.isEmpty()) held++;
        if (!canHold()) release();
    }

    private static Vec3 interpolate(Vec3 from, Vec3 to, double t) {
        return from.addVector((to.xCoord - from.xCoord) * t, (to.yCoord - from.yCoord) * t, (to.zCoord - from.zCoord) * t);
    }

    private void render(RenderWorldEvent event) {
        if (!showEsp.get() || pending.isEmpty()) return;
        EntityLivingBase entity = target;
        Vec3 from = previous;
        Vec3 to = current;
        if (entity == null || from == null || to == null) return;
        Vec3 pos = interpolate(from, to, event.getPartialTicks());
        double half = entity.width / 2.0;
        AxisAlignedBB box = new AxisAlignedBB(pos.xCoord - half, pos.yCoord, pos.zCoord - half,
                pos.xCoord + half, pos.yCoord + entity.height, pos.zCoord + half);
        WorldRenderUtils.fill(box, boxColor.get());
        WorldRenderUtils.outline(box, outlineWidth.get(), outlineColor.get());
    }
}
