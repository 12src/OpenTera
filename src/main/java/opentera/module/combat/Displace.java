package opentera.module.combat;

import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;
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
import opentera.event.AttackEntityEvent;
import opentera.event.ClientTickStartEvent;
import opentera.event.RenderWorldEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.pit.PitEnchantmentType;
import opentera.util.ModuleUtils;
import opentera.util.PitUtils;
import opentera.util.WorldRenderUtils;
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
    private int attempted;
    private boolean waiting;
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
        ModuleUtils.init(config, false, 0, this::enable, this::disable);
    }

    private void enable() {
        active = true;
        ModuleUtils.events().register(this, AttackEntityEvent.class, -1, this::attack);
        ModuleUtils.events().register(this, ClientTickStartEvent.class, this::update);
        ModuleUtils.events().register(this, RenderWorldEvent.class, this::render);
    }

    private void disable() {
        ModuleUtils.events().unregister(this);
        active = waiting = sprintSpent = false;
        victim = arrow = cachedTarget = null;
        appliedOffset = 0;
    }

    private void attack(AttackEntityEvent event) {
        if (event.isCancelled() || !(event.getTarget() instanceof EntityLivingBase)) return;
        if (victim != event.getTarget()) {
            victim = (EntityLivingBase) event.getTarget();
            hurt = victim.hurtTime;
            waiting = false;
            nextHit = tick;
        }
        if (tick >= nextHit) {
            nextHit = tick + 10;
            attempted = tick;
            waiting = sprintSpent = true;
        }
    }

    private void update(ClientTickStartEvent event) {
        tick++;
        if (mc.thePlayer == null || victim == null || !victim.isEntityAlive() || victim.worldObj != mc.theWorld) {
            victim = null;
            waiting = sprintSpent = false;
            return;
        }
        if (!mc.thePlayer.isSprinting()) sprintSpent = false;
        if (victim.hurtTime > hurt) waiting = false;
        if (waiting && tick - attempted > 6) {
            waiting = sprintSpent = false;
            nextHit = tick;
        }
        hurt = victim.hurtTime;
    }

    private Float nearestVoid(EntityLivingBase target) {
        if (cachedTarget == target && cachedTick == tick) return cachedDirection;
        cachedTarget = target;
        cachedTick = tick;
        BlockPos center = new BlockPos(target);
        double best = 25;
        Float yaw = null;
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                BlockPos pos = center.add(x, 0, z);
                double dx = pos.getX() + 0.5 - target.posX;
                double dz = pos.getZ() + 0.5 - target.posZ;
                double distance = dx * dx + dz * dz;
                if (distance >= best || !mc.theWorld.isBlockLoaded(pos)) continue;
                while (pos.getY() >= 0 && mc.theWorld.isAirBlock(pos)) pos = pos.down();
                if (pos.getY() >= 0) continue;
                best = distance;
                yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            }
        }
        cachedDirection = yaw;
        return yaw;
    }

    boolean applies(EntityLivingBase target) {
        EntityPlayerSP player = mc.thePlayer;
        if (!active || !overKeepSprint.get() && ModuleUtils.enabled(keepSprint).get() && !player.onGround) return false;
        if (disableInSpawn.get() && PitUtils.inSpawn(player)) return false;
        if (requiresEnchantment.get() && EnchantmentHelper.getKnockbackModifier(player) == 0) return false;
        if (requiresSomber.get() && !PitUtils.hasEnchantment(player, PitEnchantmentType.P_SOMBER)) return false;
        double yaw = Math.toRadians(target.rotationYaw);
        if (requiresFleeing.get() && (target.posZ - player.posZ) * Math.cos(yaw)
                - (target.posX - player.posX) * Math.sin(yaw) <= 0) return false;
        return direction.get() != 3 || nearestVoid(target) != null;
    }

    int attacksPerSecond() {
        return cps.get();
    }

    double clickVariance() {
        return variance.get();
    }

    float restoreYaw(float yaw) {
        float restored = yaw - appliedOffset;
        appliedOffset = 0;
        return restored;
    }

    float turn(EntityLivingBase target, float yaw) {
        if (!applies(target) || !overKeepSprint.get() && keepSprint.wouldCancel(target)
                || victim == target && tick + 1 < nextHit) return yaw;
        if ((!mc.thePlayer.isSprinting() || sprintSpent)
                && EnchantmentHelper.getKnockbackModifier(mc.thePlayer) == 0) return yaw;
        float original = yaw;
        int limit = offset.get();
        if (direction.get() == 3) {
            Float desired = nearestVoid(target);
            if (desired == null) return yaw;
            yaw += MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(desired - yaw), -limit, limit);
        } else {
            boolean left = direction.get() == 1 || direction.get() == 0 && ThreadLocalRandom.current().nextBoolean();
            yaw += left ? -limit : limit;
        }
        appliedOffset = yaw - original;
        if (appliedOffset != 0 && overKeepSprint.get()) keepSprint.allowDisplacedHit();
        shownAt = tick;
        arrow = target;
        return heading = yaw;
    }

    private void render(RenderWorldEvent event) {
        if (!showKnockback.get() || arrow == null || tick - shownAt > 10) return;
        Vec3 pos = WorldRenderUtils.position(arrow, event.getPartialTicks()).addVector(0, 0.25, 0);
        double dx = -Math.sin(Math.toRadians(heading));
        double dz = Math.cos(Math.toRadians(heading));
        int color = knockbackColor.get();
        WorldRenderUtils.beginOverlay();
        GlStateManager.disableCull();
        try {
            Tessellator tess = Tessellator.getInstance();
            WorldRenderer buffer = tess.getWorldRenderer();
            buffer.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_COLOR);
            WorldRenderUtils.vertex(buffer, pos.xCoord + 2 * dx, pos.yCoord, pos.zCoord + 2 * dz, color);
            WorldRenderUtils.vertex(buffer, pos.xCoord + dz, pos.yCoord, pos.zCoord - dx, color);
            WorldRenderUtils.vertex(buffer, pos.xCoord - dz, pos.yCoord, pos.zCoord + dx, color);
            tess.draw();
        } finally {
            GlStateManager.enableCull();
            WorldRenderUtils.endOverlay();
        }
    }
}
