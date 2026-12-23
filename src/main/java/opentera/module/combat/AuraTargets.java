package opentera.module.combat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import opentera.config.BooleanOption;
import opentera.config.DoubleOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfigGroup;
import opentera.game.RotationUtils;
import opentera.game.pit.PitEnchantmentType;
import opentera.game.pit.PitMysticItem;

final class AuraTargets {
    private final Minecraft mc;
    private final TargetUtils targeting;
    private IntOption fov;
    private IntOption switchingFov;
    private DoubleOption swingRange;
    private IntOption healthThreshold;
    private IntOption mindAssaultThreshold;
    private BooleanOption players;
    private BooleanOption hostiles;
    private BooleanOption mobs;
    private BooleanOption botCheck;

    AuraTargets(Minecraft mc, TargetUtils targeting) {
        this.mc = mc;
        this.targeting = targeting;
    }

    void configureRange(ModuleConfigGroup general) {
        fov = general.addInt("FOV", 120, 1, 360, " deg",
                "How far off your crosshair a target may stand");
        switchingFov = general.addInt("Switching FOV", 10, 0, 90, " deg",
                "How far off the current target another one may stand to be hit while the current one is invulnerable");
        swingRange = general.addDouble("Swing Range", 4.0, 3.0, 6.0, 1, " b",
                "How far away a target is still swung at");
    }

    void configurePriority(ModuleConfigGroup general) {
        healthThreshold = general.addInt("Health Threshold", 4, 0, 20, " HP",
                "Health below which a target is finished off first");
        mindAssaultThreshold = general.addInt("Mind Assault Threshold", 8, 0, 20, " HP",
                "The same threshold while you are wearing Mind Assault");
    }

    void configureTypes(ModuleConfigGroup targets) {
        players = targets.addBoolean("Players", true,
                "Whether to swing at other players");
        hostiles = targets.addBoolean("Hostiles", false,
                "Whether to swing at monsters");
        mobs = targets.addBoolean("Mobs", false,
                "Whether to swing at animals, villagers and anything else alive");
        botCheck = targets.addBoolean("Bot Check", true,
                "Whether to skip the NPCs standing around the Pit");
    }

    static boolean immune(EntityLivingBase entity) {
        return entity.hurtResistantTime > entity.maxHurtResistantTime / 2;
    }

    Vec3 eyePosition() {
        return mc.thePlayer.getPositionVector().addVector(0, mc.thePlayer.getEyeHeight(), 0);
    }

    EntityLivingBase choose() {
        EntityPlayerSP player = mc.thePlayer;
        List<EntityLivingBase> candidates = candidates(player);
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
        return switchIfImmune(player, nearby, best);
    }

    private EntityLivingBase switchIfImmune(EntityPlayerSP player, List<EntityLivingBase> nearby, EntityLivingBase best) {
        float cone = switchingFov.get();
        if (cone <= 0 || !immune(best)) return best;
        Vec3 position = player.getPositionVector();
        Vec3 view = position.addVector(0, player.getEyeHeight(), 0);
        return nearby.stream().filter(entity -> entity != best && !immune(entity))
                .filter(entity -> RotationUtils.angleBetween(position, best, entity) <= cone)
                .min(Comparator.comparingDouble(entity -> RotationUtils.hitBox(entity).isVecInside(view)
                        ? 0 : RotationUtils.angleBetween(position, best, entity))).orElse(best);
    }

    private List<EntityLivingBase> candidates(EntityPlayerSP player) {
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
        return candidates;
    }

    private static EntityLivingBase pick(List<EntityLivingBase> candidates, int threshold,
                                         Comparator<EntityLivingBase> byYaw) {
        return candidates.stream().filter(entity -> entity.getHealth() + entity.getAbsorptionAmount() < threshold)
                .min(byYaw).orElseGet(() -> candidates.stream().min(byYaw).orElse(null));
    }

    Vec3 aimPoint(EntityLivingBase entity) {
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

    Vec3 intercept(EntityLivingBase target, float yaw, float pitch) {
        double reach = mc.playerController.getBlockReachDistance();
        Vec3 eyes = eyePosition();
        Vec3 direction = RotationUtils.direction(yaw, pitch);
        Vec3 end = eyes.addVector(direction.xCoord * reach, direction.yCoord * reach, direction.zCoord * reach);
        AxisAlignedBB box = RotationUtils.hitBox(target);
        if (box.isVecInside(eyes)) return eyes;
        MovingObjectPosition hit = box.calculateIntercept(eyes, end);
        return hit == null || eyes.distanceTo(hit.hitVec) > 3 ? null : hit.hitVec;
    }
}
