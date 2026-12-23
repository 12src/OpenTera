package opentera.module.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import opentera.game.HypixelUtils;
import opentera.module.profile.ProfileList;

public final class TargetUtils {
    private final ProfileList truce;
    private final Focus focus;

    public TargetUtils(ProfileList truce, Focus focus) {
        this.truce = truce;
        this.focus = focus;
    }

    public boolean canTarget(EntityLivingBase entity, boolean players, boolean hostileMobs, boolean otherMobs,
                             boolean checkPlayer) {
        Minecraft mc = Minecraft.getMinecraft();
        if (entity == mc.thePlayer || entity == mc.getRenderViewEntity() || !entity.isEntityAlive()
                || entity instanceof EntityArmorStand) return false;
        if (!(entity instanceof EntityPlayer)) return entity instanceof IMob ? hostileMobs : otherMobs;
        if (!players || truce.preventsAttack(entity.getUniqueID()) || focus.isHidden(entity.getUniqueID())) return false;
        return !checkPlayer || !(entity instanceof EntityOtherPlayerMP) || HypixelUtils.isPlayer((EntityOtherPlayerMP) entity);
    }
}
