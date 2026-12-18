package opentera.module.combat;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Queue;
import java.util.concurrent.FutureTask;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.network.NetHandlerPlayClient;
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
import opentera.event.AttackEntityEvent;
import opentera.event.PacketReceiveEvent;
import opentera.event.PlayerTickStartEvent;
import opentera.event.RenderWorldEvent;
import opentera.event.WorldUnloadEvent;
import opentera.mixin.AccessorMinecraft;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.player.Blink;
import opentera.util.ModuleUtils;
import opentera.util.PitUtils;
import opentera.util.RotationUtils;
import opentera.util.TargetUtils;
import opentera.util.WorldRenderUtils;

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
    private final Queue<Packet<?>> pending = new ArrayDeque<>();
    private final Blink blink;
    private EntityLivingBase target;
    private EntityLivingBase attacked;
    private long lastAttack;
    private Vec3 server;
    private Vec3 previous;
    private Vec3 current;
    private int steps;
    private int held;
    private boolean exhausted;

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
        ModuleUtils.init(config, false, 0, this::enable, this::disable);
    }

    private void enable() {
        ModuleUtils.events().register(this, WorldUnloadEvent.class, event -> reset());
        ModuleUtils.events().register(this, AttackEntityEvent.class, this::attack);
        ModuleUtils.events().register(this, PacketReceiveEvent.class, -1, this::receive);
        ModuleUtils.events().register(this, PlayerTickStartEvent.class, this::tick);
        ModuleUtils.events().register(this, RenderWorldEvent.class, this::render);
    }

    private void disable() {
        ModuleUtils.events().unregister(this);
        synchronized (this) {
            release();
            reset();
        }
    }

    private void attack(AttackEntityEvent event) {
        if (event.isCancelled() || !(event.getTarget() instanceof EntityLivingBase)) return;
        attacked = (EntityLivingBase) event.getTarget();
        lastAttack = System.currentTimeMillis();
    }

    private EntityLivingBase resolve() {
        if (aura.target() != null) return aura.target();
        EntityPlayerSP player = mc.thePlayer;
        double reach = mc.playerController.getBlockReachDistance();
        if (attacked != null && !attacked.isDead && attacked.worldObj == mc.theWorld
                && System.currentTimeMillis() - lastAttack < 3000 && player.getDistanceToEntity(attacked) <= reach + 2) {
            return attacked;
        }
        return mc.theWorld.getEntitiesWithinAABB(EntityLivingBase.class,
                player.getEntityBoundingBox().expand(reach, reach, reach)).stream()
                .filter(e -> player.getDistanceToEntity(e) <= reach)
                .filter(e -> targeting.canTarget(e, players.get(), hostiles.get(), mobs.get(), botCheck.get()))
                .min(Comparator.comparingDouble(e -> RotationUtils.yawDifference(player.getPositionVector(),
                        player.rotationYaw, e))).orElse(null);
    }

    private boolean canHold() {
        if (target == null || target.isDead || exhausted || held >= delay.get() || mc.thePlayer == null
                || disableInSpawn.get() && PitUtils.inSpawn(mc.thePlayer)) return false;
        Vec3 eyes = mc.thePlayer.getPositionEyes(1);
        AxisAlignedBB box = RotationUtils.hitBox(target);
        AxisAlignedBB actual = box.offset(server.xCoord - target.posX, server.yCoord - target.posY, server.zCoord - target.posZ);
        return RotationUtils.distanceSquared(eyes, box) < 9 && RotationUtils.distanceSquared(eyes, actual) >= 9;
    }

    private synchronized void receive(PacketReceiveEvent event) {
        if (event.isCancelled() || target == null || target.worldObj != mc.theWorld || mc.thePlayer == null) return;
        Packet<?> packet = event.getPacket();
        if (packet instanceof S14PacketEntity) {
            S14PacketEntity move = (S14PacketEntity) packet;
            if (move.getEntity(mc.theWorld) == target) {
                server = server.addVector(move.func_149062_c() / 32.0, move.func_149061_d() / 32.0,
                        move.func_149064_e() / 32.0);
                steps = 3;
            }
        } else if (packet instanceof S18PacketEntityTeleport) {
            S18PacketEntityTeleport move = (S18PacketEntityTeleport) packet;
            if (move.getEntityId() == target.getEntityId()) {
                server = new Vec3(move.getX() / 32.0, move.getY() / 32.0, move.getZ() / 32.0);
                steps = 3;
            }
        } else if (packet instanceof S0BPacketAnimation) {
            S0BPacketAnimation animation = (S0BPacketAnimation) packet;
            int id = animation.getEntityID();
            if (animation.getAnimationType() == 1 && (id == mc.thePlayer.getEntityId()
                    || releaseOnHit.get() && id == target.getEntityId())) {
                release();
                return;
            }
        }
        if (pending.isEmpty() && !canHold()) return;
        pending.add(packet);
        event.setCancelled(true);
    }

    @SuppressWarnings("unchecked")
    private void release() {
        if (held >= delay.get()) exhausted = true;
        held = 0;
        NetHandlerPlayClient handler = mc.getNetHandler();
        if (handler == null || !handler.getNetworkManager().isChannelOpen() || target == null || target.worldObj != mc.theWorld) {
            pending.clear();
            return;
        }
        WorldClient world = mc.theWorld;
        Queue<FutureTask<?>> tasks = ((AccessorMinecraft) mc).getScheduledTasks();
        synchronized (tasks) {
            while (!pending.isEmpty()) {
                Packet<NetHandlerPlayClient> packet = (Packet<NetHandlerPlayClient>) pending.remove();
                tasks.add(new FutureTask<>(() -> {
                    if (mc.getNetHandler() == handler && mc.theWorld == world) packet.processPacket(handler);
                }, null));
            }
        }
    }

    private synchronized void reset() {
        pending.clear();
        attacked = target = null;
        current = previous = server = null;
        held = steps = 0;
        exhausted = false;
    }

    private synchronized void tick(PlayerTickStartEvent event) {
        EntityLivingBase next = resolve();
        if (next != target || ModuleUtils.enabled(blink).get()) {
            release();
            target = next;
            exhausted = false;
            steps = 0;
            if (target == null) return;
            previous = current = server = new Vec3(target.serverPosX / 32.0, target.serverPosY / 32.0, target.serverPosZ / 32.0);
        }
        if (target == null) return;
        if (mc.thePlayer.getDistanceToEntity(target) > mc.playerController.getBlockReachDistance()) exhausted = false;
        previous = current;
        current = steps > 0 ? interpolate(previous, server, 1.0 / steps--) : server;
        if (!pending.isEmpty()) {
            held++;
            if (!canHold()) release();
        }
    }

    private static Vec3 interpolate(Vec3 from, Vec3 to, double t) {
        return from.addVector((to.xCoord - from.xCoord) * t, (to.yCoord - from.yCoord) * t, (to.zCoord - from.zCoord) * t);
    }

    private synchronized void render(RenderWorldEvent event) {
        if (!showEsp.get() || pending.isEmpty() || target == null) return;
        Vec3 pos = interpolate(previous, current, event.getPartialTicks());
        double half = target.width / 2;
        AxisAlignedBB box = new AxisAlignedBB(pos.xCoord - half, pos.yCoord, pos.zCoord - half,
                pos.xCoord + half, pos.yCoord + target.height, pos.zCoord + half);
        WorldRenderUtils.fill(box, boxColor.get());
        WorldRenderUtils.outline(box, outlineWidth.get(), outlineColor.get());
    }
}
