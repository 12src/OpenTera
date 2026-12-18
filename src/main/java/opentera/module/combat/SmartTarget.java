package opentera.module.combat;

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
import opentera.event.AttackEntityEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ProfileList;
import opentera.pit.PitEnchantmentType;
import opentera.util.ModuleUtils;
import opentera.util.PitUtils;
import opentera.util.RotationUtils;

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
        ModuleUtils.init(config, true, 0, this::enable, this::disable);
    }

    private void enable() {
        ModuleUtils.events().register(this, AttackEntityEvent.class, this::attack);
    }

    private void disable() {
        ModuleUtils.events().unregister(this);
    }

    private void attack(AttackEntityEvent event) {
        if (event.isCancelled() || aura.isAttacking()) return;
        EntityPlayerSP player = mc.thePlayer;
        Vec3 eyes = player.getPositionEyes(1);
        Vec3 delta = player.getLookVec();
        double reach = mc.playerController.getBlockReachDistance();
        double x = delta.xCoord * reach, y = delta.yCoord * reach, z = delta.zCoord * reach;
        Vec3 end = eyes.addVector(x, y, z);
        AxisAlignedBB area = player.getEntityBoundingBox().addCoord(x, y, z).expand(1, 1, 1);
        int threshold = PitUtils.hasEnchantment(player, PitEnchantmentType.P_MIND_ASSAULT)
                ? mindAssaultThreshold.get() : healthThreshold.get();
        EntityLivingBase best = null;
        double score = Double.NEGATIVE_INFINITY;
        for (EntityLivingBase target : mc.theWorld.getEntitiesWithinAABB(EntityLivingBase.class, area)) {
            if (target == player || target instanceof EntityArmorStand || !target.isEntityAlive()
                    || target.hurtResistantTime > target.maxHurtResistantTime / 2
                    || truce.preventsAttack(target.getUniqueID()) || focus.isHidden(target.getUniqueID())) continue;
            AxisAlignedBB box = RotationUtils.hitBox(target);
            MovingObjectPosition hit = box.calculateIntercept(eyes, end);
            if (!box.isVecInside(eyes) && hit == null) continue;
            double distance = box.isVecInside(eyes) ? 0 : eyes.distanceTo(hit.hitVec);
            if (distance > 3) continue;
            double value = (target.getHealth() + target.getAbsorptionAmount() <= threshold ? 3 : 0) - distance;
            if (value > score) {
                best = target;
                score = value;
            }
        }
        if (best == null || best == event.getTarget()) return;
        event.setCancelled(true);
        mc.playerController.attackEntity(player, best);
        if (best.hurtResistantTime <= best.maxHurtResistantTime / 2) best.hurtResistantTime = best.maxHurtResistantTime;
    }
}
