package opentera.module.combat;

import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import opentera.config.BooleanOption;
import opentera.config.ColorOption;
import opentera.config.DoubleOption;
import opentera.config.EnumOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.player.AttackEntityEvent;
import opentera.event.render.RenderWorldEvent;
import opentera.game.pit.PitEnchantmentType;
import opentera.game.pit.PitUtils;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.render.WorldRenderUtils;
import org.lwjgl.opengl.GL11;

public final class Displace implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final KeepSprint keepSprint;
    private EnumOption direction;
    private IntOption offset;
    private IntOption cps;
    private DoubleOption variance;
    private BooleanOption disableInSpawn;
    private BooleanOption requiresSomber;
    private BooleanOption requiresEnchantment;
    private BooleanOption requiresFleeing;
    private BooleanOption overKeepSprint;
    private BooleanOption showKnockback;
    private ColorOption knockbackColor;
    private boolean active;
    private int tick;
    private int nextHit;
    private int attempted = Integer.MIN_VALUE;
    private boolean sprintSpent;
    private EntityLivingBase victim;
    private int hurt;
    private EntityLivingBase arrow;
    private int shownAt;
    private float heading;
    private float appliedOffset;
    private EntityLivingBase cachedTarget;
    private int cachedTick;
    private Float cachedDirection;

    public Displace(KeepSprint keepSprint) {
        this.keepSprint = keepSprint;
    }

    @Override
    public String getName() {
        return "Displace";
    }

    @Override
    public Category getCategory() {
        return Category.COMBAT;
    }

    @Override
    public String getDescription() {
        return "Turns the knockback of KillAura's sprint hits to one side instead of straight away from you";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        direction = general.addEnum("Direction", 0, Arrays.asList("Random", "Left", "Right", "Void"),
                "Which side the knockback is turned toward, picked again for every hit while random; void aims at the nearest void within 5 blocks and holds off without one");
        offset = general.addInt("Offset", 180, 0, 180, " deg",
                "How far the knockback is turned from straight away from you");
        cps = general.addInt("CPS", 5, 1, 20, "",
                "How many attacks KillAura sends each second while this is enabled");
        variance = general.addDouble("Variance", 0, 0, 1, 1, "",
                "How much that rate drifts from one second to the next");
        disableInSpawn = general.addBoolean("Disable In Spawn", true,
                "Whether to stop while inside the Pit spawn");
        requiresSomber = general.addBoolean("Requires Somber", false,
                "Whether to run only while wearing Somber pants");
        requiresEnchantment = general.addBoolean("Requires Enchantment", false,
                "Whether to run only while holding an item with Knockback I or higher");
        requiresFleeing = general.addBoolean("Requires Fleeing", false,
                "Whether to run only while the target faces away from you");
        overKeepSprint = general.addBoolean("Over KeepSprint", true,
                "Whether a displaced hit still goes out where KeepSprint would drop it to hold on to your sprint");
        ModuleConfigGroup esp = config.getOrCreateGroup("ESP");
        showKnockback = esp.addBoolean("Show Knockback", true,
                "Whether to draw an arrow the way a displaced hit sends the target");
        knockbackColor = esp.addColor("Knockback Color", 0xC0FF5555,
                "Colour of that arrow");
        ModuleToggle.register(config, false, 0, this::enable, this::disable);
    }

    private void enable() {
        active = true;
        EventBus.CLIENT.register(this, AttackEntityEvent.class, -1, this::attack);
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, this::update);
        EventBus.CLIENT.register(this, RenderWorldEvent.class, this::render);
    }

    private void disable() {
        EventBus.CLIENT.unregister(this);
        active = false;
        keepSprint.setDisplacementOverride(null);
        appliedOffset = 0;
        arrow = victim = cachedTarget = null;
        attempted = Integer.MIN_VALUE;
        sprintSpent = false;
    }

    private void attack(AttackEntityEvent event) {
        if (event.isCancelled() || !(event.getTarget() instanceof EntityLivingBase)) return;
        EntityLivingBase target = (EntityLivingBase) event.getTarget();
        if (victim != target) {
            victim = target;
            hurt = victim.hurtTime;
            nextHit = tick;
            attempted = Integer.MIN_VALUE;
        }
        if (tick >= nextHit) {
            nextHit = tick + 10;
            attempted = tick;
            sprintSpent = true;
        }
    }

    private void update(ClientTickStartEvent event) {
        tick++;
        keepSprint.setDisplacementOverride(null);
        if (mc.thePlayer == null || mc.theWorld == null) {
            victim = null;
            attempted = Integer.MIN_VALUE;
            sprintSpent = false;
            return;
        }
        if (!mc.thePlayer.isSprinting()) sprintSpent = false;
        if (victim == null) return;
        if (!victim.isEntityAlive()) {
            victim = null;
            attempted = Integer.MIN_VALUE;
            return;
        }
        if (victim.hurtTime > hurt) {
            attempted = Integer.MIN_VALUE;
        } else if (attempted != Integer.MIN_VALUE && tick - attempted > 6) {
            attempted = Integer.MIN_VALUE;
            nextHit = tick;
            sprintSpent = false;
        }
        hurt = victim.hurtTime;
    }

    private Float nearestVoid(EntityLivingBase target) {
        if (cachedTarget == target && cachedTick == tick) return cachedDirection;
        cachedTarget = target;
        cachedTick = tick;
        cachedDirection = null;
        BlockPos center = new BlockPos(target);
        double best = 25;
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                BlockPos pos = center.add(x, 0, z);
                double dx = pos.getX() + 0.5 - target.posX;
                double dz = pos.getZ() + 0.5 - target.posZ;
                double distance = dx * dx + dz * dz;
                if (distance > best || !isVoid(pos)) continue;
                best = distance;
                cachedDirection = (float) Math.toDegrees(Math.atan2(-dx, dz));
            }
        }
        return cachedDirection;
    }

    private boolean isVoid(BlockPos pos) {
        if (!mc.theWorld.isBlockLoaded(new BlockPos(pos.getX(), 0, pos.getZ()))) return false;
        for (; pos.getY() >= 0; pos = pos.down()) {
            if (mc.theWorld.getBlockState(pos).getBlock().getMaterial() != Material.air) return false;
        }
        return true;
    }

    boolean applies(EntityLivingBase target) {
        EntityPlayerSP player = mc.thePlayer;
        if (!active) return false;
        if (!overKeepSprint.get()) {
            BooleanOption enabled = ModuleToggle.enabled(keepSprint);
            if (enabled != null && enabled.get() && !player.onGround) return false;
        }
        if (disableInSpawn.get() && PitUtils.inSpawn(player)) return false;
        if (requiresEnchantment.get() && EnchantmentHelper.getKnockbackModifier(player) == 0) return false;
        if (requiresSomber.get() && !PitUtils.hasEnchantment(player, PitEnchantmentType.P_SOMBER)) return false;
        if (requiresFleeing.get() && !isFleeing(player, target)) return false;
        return !direction.getSelected().equals("Void") || nearestVoid(target) != null;
    }

    private static boolean isFleeing(EntityPlayerSP player, EntityLivingBase target) {
        double dx = target.posX - player.posX;
        double dz = target.posZ - player.posZ;
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance == 0) return false;
        double yaw = Math.toRadians(target.rotationYaw);
        return -Math.sin(yaw) * (dx / distance) + Math.cos(yaw) * (dz / distance) > 0;
    }

    int attacksPerSecond() {
        return cps.get();
    }

    double clickVariance() {
        return variance.get();
    }

    float restoreYaw(float yaw) {
        float restored = yaw - appliedOffset;
        keepSprint.setDisplacementOverride(appliedOffset != 0 ? overKeepSprint : null);
        appliedOffset = 0;
        return restored;
    }

    boolean canTurn(EntityLivingBase target) {
        if (!applies(target) || !overKeepSprint.get() && keepSprint.wouldCancel(target)
                || victim == target && tick + 1 < nextHit) return false;
        return mc.thePlayer.isSprinting() && !sprintSpent || EnchantmentHelper.getKnockbackModifier(mc.thePlayer) != 0;
    }

    float turn(EntityLivingBase target, float yaw) {
        if (!canTurn(target)) return yaw;
        int limit = offset.get();
        String side = direction.getSelected();
        if (side.equals("Void")) {
            appliedOffset = MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(nearestVoid(target) - yaw), -limit, limit);
        } else {
            boolean right = side.equals("Right") || !side.equals("Left") && ThreadLocalRandom.current().nextBoolean();
            appliedOffset = right ? limit : -limit;
        }
        arrow = target;
        heading = yaw + appliedOffset;
        shownAt = tick;
        return heading;
    }

    private void render(RenderWorldEvent event) {
        if (!showKnockback.get() || arrow == null || tick - shownAt > 10) return;
        int color = knockbackColor.get();
        double radians = Math.toRadians(heading);
        double dx = -Math.sin(radians);
        double dz = Math.cos(radians);
        Vec3 pos = WorldRenderUtils.position(arrow, event.getPartialTicks());
        WorldRenderUtils.beginOverlay();
        GlStateManager.disableCull();
        Tessellator tess = Tessellator.getInstance();
        WorldRenderer buffer = tess.getWorldRenderer();
        buffer.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_COLOR);
        WorldRenderUtils.vertex(buffer, pos.xCoord + 2 * dx, pos.yCoord, pos.zCoord + 2 * dz, color);
        WorldRenderUtils.vertex(buffer, pos.xCoord - dz * 0.25, pos.yCoord, pos.zCoord + dx * 0.25, color);
        WorldRenderUtils.vertex(buffer, pos.xCoord + dz * 0.25, pos.yCoord, pos.zCoord - dx * 0.25, color);
        tess.draw();
        GlStateManager.enableCull();
        WorldRenderUtils.endOverlay();
    }
}
