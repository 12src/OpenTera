package opentera.module.combat;

import java.util.Comparator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.player.AttackEntityEvent;
import opentera.game.RotationUtils;
import opentera.game.pit.PitEnchantmentType;
import opentera.game.pit.PitUtils;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.module.profile.ProfileList;

public final class SmartTarget implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final KillAura aura;
    private final ProfileList truce;
    private final Focus focus;
    private IntOption healthThreshold;
    private IntOption mindAssaultThreshold;

    public SmartTarget(KillAura aura, ProfileList truce, Focus focus) {
        this.aura = aura;
        this.truce = truce;
        this.focus = focus;
    }

    @Override
    public String getName() {
        return "SmartTarget";
    }

    @Override
    public Category getCategory() {
        return Category.COMBAT;
    }

    @Override
    public String getDescription() {
        return "Sends your click to the best target near your crosshair instead of the one you aimed at";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        healthThreshold = general.addInt("Health Threshold", 4, 0, 20, " HP",
                "Health below which a target is finished off first");
        mindAssaultThreshold = general.addInt("Mind Assault Threshold", 8, 0, 20, " HP",
                "The same threshold while you are wearing Mind Assault");
        ModuleToggle.register(config, true, 0, this::enable, this::disable);
    }

    private void enable() {
        EventBus.CLIENT.register(this, AttackEntityEvent.class, this::attack);
    }

    private void disable() {
        EventBus.CLIENT.unregister(this);
    }

    private void attack(AttackEntityEvent event) {
        if (event.isCancelled() || aura.isAttacking()) return;
        EntityPlayerSP player = mc.thePlayer;
        Vec3 eyes = player.getPositionVector().addVector(0, player.getEyeHeight(), 0);
        Vec3 delta = player.getLookVec();
        double reach = mc.playerController.getBlockReachDistance();
        double x = delta.xCoord * reach, y = delta.yCoord * reach, z = delta.zCoord * reach;
        Vec3 end = eyes.addVector(x, y, z);
        AxisAlignedBB area = player.getEntityBoundingBox().addCoord(x, y, z).expand(1, 1, 1);
        int threshold = PitUtils.hasEnchantment(player, PitEnchantmentType.P_MIND_ASSAULT)
                ? mindAssaultThreshold.get() : healthThreshold.get();
        EntityLivingBase best = mc.theWorld.getEntitiesWithinAABB(EntityLivingBase.class, area).stream()
                .filter(target -> target != mc.thePlayer && !(target instanceof EntityArmorStand))
                .filter(EntityLivingBase::canBeCollidedWith)
                .filter(target -> target.hurtResistantTime <= target.maxHurtResistantTime / 2)
                .filter(target -> !truce.preventsAttack(target.getUniqueID()) && !focus.isHidden(target.getUniqueID()))
                .filter(target -> distance(target, eyes, end) < 3)
                .max(Comparator.comparingDouble(target ->
                        (target.getHealth() + target.getAbsorptionAmount() < threshold ? 3 : 0)
                                - distance(target, eyes, end)))
                .orElse(null);
        if (best == null || best == event.getTarget()) return;
        event.setCancelled(true);
        mc.playerController.attackEntity(player, best);
        if (best.hurtResistantTime <= best.maxHurtResistantTime / 2) best.hurtResistantTime = best.maxHurtResistantTime;
    }

    private static double distance(EntityLivingBase target, Vec3 eyes, Vec3 end) {
        AxisAlignedBB box = RotationUtils.hitBox(target);
        if (box.isVecInside(eyes)) return 0;
        MovingObjectPosition hit = box.calculateIntercept(eyes, end);
        return hit == null ? Double.MAX_VALUE : eyes.distanceTo(hit.hitVec);
    }
}
