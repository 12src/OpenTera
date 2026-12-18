package opentera.module.pit;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.particle.EntitySpellParticleFX;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import opentera.config.BooleanOption;
import opentera.config.ColorOption;
import opentera.config.DoubleOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.ArrowVelocityEvent;
import opentera.event.ClientTickStartEvent;
import opentera.event.PacketSendEvent;
import opentera.event.ParticleSpawnEvent;
import opentera.event.RenderWorldEvent;
import opentera.event.WorldUnloadEvent;
import opentera.mixin.AccessorEntityArrow;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ProfileList;
import opentera.pit.PitEnchantmentType;
import opentera.pit.PitMysticItem;
import opentera.util.ArrowUtils;
import opentera.util.HypixelUtils;
import opentera.util.MessageLevel;
import opentera.util.MessageUtils;
import opentera.util.ModuleUtils;
import opentera.util.PitUtils;
import opentera.util.WorldRenderUtils;
import org.lwjgl.opengl.GL11;

public final class TelebowEsp implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final VenomTimer venom;
    private final ProfileList enemy;
    private final ProfileList watch;
    private final ProfileList truce;
    private BooleanOption showSelf;
    private BooleanOption particleCheck;
    private BooleanOption showTrajectory;
    private DoubleOption lineWidth;
    private BooleanOption showPillars;
    private BooleanOption showName;
    private DoubleOption nameScale;
    private DoubleOption linger;
    private BooleanOption shotMessage;
    private BooleanOption shotSound;
    private IntOption volume;
    private DoubleOption pitch;
    private BooleanOption listedOnly;
    private ColorOption trajectoryColor;
    private ColorOption pillarColor;
    private ColorOption enemyTrajectoryColor;
    private ColorOption enemyPillarColor;
    private ColorOption truceTrajectoryColor;
    private ColorOption trucePillarColor;
    private final Map<EntityArrow, List<Vec3>> shots = new HashMap<>();
    private final Map<EntityArrow, List<Vec3>> pending = new HashMap<>();
    private final Map<EntityArrow, Integer> landed = new HashMap<>();
    private int sinceRelease = 10;

    public TelebowEsp(VenomTimer venom, ProfileList enemy, ProfileList watch, ProfileList truce) {
        this.venom = venom;
        this.enemy = enemy;
        this.watch = watch;
        this.truce = truce;
    }

    @Override
    public String getName() {
        return "TelebowESP";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Draws the flight path and landing spot of every Telebow shot";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        showSelf = general.addBoolean("Show Self", true,
                "Whether to draw your own Telebow shots as well as everyone else's");
        particleCheck = general.addBoolean("Particle Check", true,
                "Whether a shot stays hidden until a Telebow particle trails it, dropping arrows that only looked like one");
        showTrajectory = general.addBoolean("Show Trajectory", true,
                "Whether to draw the path the arrow flies along");
        lineWidth = general.addDouble("Line Width", 2.0, 1, 5.0, 1, " px",
                "How thick the path is");
        showPillars = general.addBoolean("Show Pillars", true,
                "Whether to draw a pillar where the arrow lands");
        showName = general.addBoolean("Show Name", true,
                "Whether to write who fired the shot where the arrow lands");
        nameScale = general.addDouble("Name Scale", 1, 0.5, 4.0, 1, "x",
                "How big that name is drawn, whatever the distance");
        linger = general.addDouble("Linger", 3.0, 0, 10.0, 1, "s",
                "How long the path, pillar and name stay up after the arrow lands");
        shotMessage = general.addBoolean("Shot Message", true,
                "Whether to announce in chat who fired the shot");
        shotSound = general.addBoolean("Shot Sound", false,
                "Whether a sound plays when a shot is spotted");
        volume = general.addInt("Volume", 100, 0, 100, "%",
                "How loud that sound is");
        pitch = general.addDouble("Pitch", 1.8, 0.5, 2.0, 1, "x",
                "How high that sound is");
        listedOnly = general.addBoolean("Listed Only", false,
                "Whether the message and sound are kept to shots from a player on the enemy, watch or truce list; every shot is still drawn");
        ModuleConfigGroup colors = config.getOrCreateGroup("Colors");
        trajectoryColor = colors.addColor("Trajectory Color", 0xFFFFFFFF,
                "Colour of the path");
        pillarColor = colors.addColor("Pillar Color", 0x80FFFFFF,
                "Colour the pillar is filled with");
        enemyTrajectoryColor = colors.addColor("Enemy Trajectory Color", 0x80FF5555,
                "Colour of the path of a shot from the enemy or watch list");
        enemyPillarColor = colors.addColor("Enemy Pillar Color", 0x80FF5555,
                "Colour the pillar of a shot from the enemy or watch list is filled with");
        truceTrajectoryColor = colors.addColor("Truce Trajectory Color", 0x8000DDFF,
                "Colour of the path of a shot from the truce list");
        trucePillarColor = colors.addColor("Truce Pillar Color", 0x8000DDFF,
                "Colour the pillar of a shot from the truce list is filled with");
        ModuleUtils.init(config, true, 0, this::enable, this::disable);
    }

    private void enable() {
        ModuleUtils.events().register(this, ArrowVelocityEvent.class, this::arrow);
        ModuleUtils.events().register(this, ClientTickStartEvent.class, this::update);
        ModuleUtils.events().register(this, PacketSendEvent.class, this::release);
        ModuleUtils.events().register(this, ParticleSpawnEvent.class, this::particle);
        ModuleUtils.events().register(this, RenderWorldEvent.class, this::render);
        ModuleUtils.events().register(this, WorldUnloadEvent.class, event -> clear());
    }

    private void disable() {
        ModuleUtils.events().unregister(this);
        clear();
    }

    private void clear() {
        shots.clear();
        pending.clear();
        landed.clear();
        sinceRelease = 10;
    }

    private boolean landed(EntityArrow arrow) {
        return arrow.isDead || ((AccessorEntityArrow) arrow).isInGround();
    }

    private void release(PacketSendEvent event) {
        if (!(event.getPacket() instanceof C07PacketPlayerDigging)) return;
        C07PacketPlayerDigging packet = (C07PacketPlayerDigging) event.getPacket();
        if (packet.getStatus() != C07PacketPlayerDigging.Action.RELEASE_USE_ITEM
                || mc.thePlayer == null || !mc.thePlayer.isSneaking()) return;
        PitMysticItem item = PitMysticItem.fromItemStack(mc.thePlayer.getHeldItem());
        if (item != null && item.hasEnchantment(PitEnchantmentType.B_TELEBOW)) sinceRelease = 0;
    }

    private void arrow(ArrowVelocityEvent event) {
        EntityArrow arrow = event.getArrow();
        if (!(arrow.shootingEntity instanceof EntityPlayer)) return;
        EntityPlayer shooter = (EntityPlayer) arrow.shootingEntity;
        if (venom.isImmune(shooter)) return;
        if (shooter == mc.thePlayer) {
            if (!showSelf.get() || sinceRelease >= 10) return;
        } else if (!shooter.isSneaking() || !PitUtils.hasEnchantment(shooter, PitEnchantmentType.B_TELEBOW)) return;
        List<Vec3> path = ArrowUtils.trajectory(arrow);
        if (particleCheck.get() && !shots.containsKey(arrow)) pending.put(arrow, path);
        else confirm(arrow, path);
    }

    private void confirm(EntityArrow arrow, List<Vec3> path) {
        if (shots.put(arrow, path) != null || arrow.shootingEntity == mc.thePlayer) return;
        UUID id = arrow.shootingEntity.getUniqueID();
        if (listedOnly.get() && !enemy.contains(id) && !watch.contains(id) && !truce.contains(id)) return;
        if (shotSound.get()) mc.thePlayer.playSound("note.pling", volume.get() / 100f, (float) pitch.get());
        if (shotMessage.get()) MessageUtils.send(MessageLevel.WARNING,
                HypixelUtils.tabName(arrow.shootingEntity.getName()) + "§f shot a Telebow");
    }

    private void particle(ParticleSpawnEvent event) {
        if (pending.isEmpty()) return;
        EntityFX particle = event.getParticle();
        if (!(particle instanceof EntitySpellParticleFX) || particle.getAlpha() != 1
                || particle.getRedColorF() < 1 && particle.getGreenColorF() < 1 && particle.getBlueColorF() < 1) return;
        pending.entrySet().removeIf(entry -> {
            if (entry.getKey().getDistanceSqToEntity(particle) > 20) return false;
            confirm(entry.getKey(), entry.getValue());
            return true;
        });
    }

    private void update(ClientTickStartEvent event) {
        if (sinceRelease < 10) sinceRelease++;
        int ticks = (int) (linger.get() * 20);
        shots.keySet().removeIf(arrow -> landed(arrow) && landed.merge(arrow, 1, Integer::sum) > ticks);
        landed.keySet().retainAll(shots.keySet());
        pending.keySet().removeIf(this::landed);
    }

    private int color(EntityArrow arrow, boolean pillar) {
        UUID id = arrow.shootingEntity.getUniqueID();
        if (enemy.contains(id) || watch.contains(id)) return pillar ? enemyPillarColor.get() : enemyTrajectoryColor.get();
        if (truce.contains(id)) return pillar ? trucePillarColor.get() : truceTrajectoryColor.get();
        return pillar ? pillarColor.get() : trajectoryColor.get();
    }

    private void vertex(WorldRenderer buffer, Vec3 point, int color) {
        WorldRenderUtils.vertex(buffer, point.xCoord, point.yCoord, point.zCoord, color);
    }

    private void render(RenderWorldEvent event) {
        if (shots.isEmpty()) return;
        if (showTrajectory.get()) {
            WorldRenderUtils.beginOverlay();
            GL11.glLineWidth((float) lineWidth.get());
            Tessellator tess = Tessellator.getInstance();
            WorldRenderer buffer = tess.getWorldRenderer();
            buffer.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
            for (Map.Entry<EntityArrow, List<Vec3>> entry : shots.entrySet()) {
                int color = color(entry.getKey(), false);
                List<Vec3> path = entry.getValue();
                for (int i = 1; i < path.size(); i++) {
                    vertex(buffer, path.get(i - 1), color);
                    vertex(buffer, path.get(i), color);
                }
            }
            tess.draw();
            WorldRenderUtils.endOverlay();
        }
        if (!showPillars.get() && !showName.get()) return;
        for (Map.Entry<EntityArrow, List<Vec3>> entry : shots.entrySet()) {
            List<Vec3> path = entry.getValue();
            Vec3 end = path.get(path.size() - 1);
            double x = end.xCoord, y = end.yCoord, z = end.zCoord;
            if (showPillars.get()) WorldRenderUtils.fill(new AxisAlignedBB(x - 0.25, y, z - 0.25,
                    x + 0.25, y + 1000, z + 0.25), color(entry.getKey(), true));
            if (showName.get()) drawName(entry.getKey(), end);
        }
    }

    private void drawName(EntityArrow arrow, Vec3 end) {
        RenderManager view = mc.getRenderManager();
        double dx = end.xCoord - view.viewerPosX;
        double dy = end.yCoord + 0.5 - view.viewerPosY;
        double dz = end.zCoord - view.viewerPosZ;
        float scale = (float) (0.02666667F * nameScale.get() * Math.sqrt(dx * dx + dy * dy + dz * dz) / 16);
        WorldRenderUtils.label(HypixelUtils.tabName(arrow.shootingEntity.getName()),
                end.xCoord, end.yCoord + 0.5, end.zCoord, scale, 0, false, 0);
        GlStateManager.disableLighting();
    }
}
