package opentera.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import opentera.event.EventBus;
import opentera.event.render.DepthMaskEvent;
import opentera.event.render.RenderNameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(RendererLivingEntity.class)
public class MixinRendererLivingEntity {
    @Unique
    private static final Minecraft CLIENT = Minecraft.getMinecraft();

    @Unique
    private static RenderNameEvent postNameEvent(EntityLivingBase entity, EntityPlayer viewer) {
        boolean invisible = entity.isInvisibleToPlayer(viewer);
        RenderNameEvent event = new RenderNameEvent(entity, entity.isSneaking(),
                RendererLivingEntity.NAME_TAG_RANGE, invisible);
        EventBus.CLIENT.post(event);
        return event;
    }

    @Redirect(method = "canRenderName(Lnet/minecraft/entity/EntityLivingBase;)Z", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/EntityLivingBase;isInvisibleToPlayer(Lnet/minecraft/entity/player/EntityPlayer;)Z"))
    public boolean isNameInvisible(EntityLivingBase entity, EntityPlayer player) {
        return postNameEvent(entity, player).isInvisible();
    }

    @Redirect(method = "renderName(Lnet/minecraft/entity/EntityLivingBase;DDD)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/EntityLivingBase;isSneaking()Z"))
    public boolean isNameSneaking(EntityLivingBase entity) {
        return postNameEvent(entity, CLIENT.thePlayer).isSneaking();
    }

    @Redirect(method = "renderName(Lnet/minecraft/entity/EntityLivingBase;DDD)V", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/renderer/entity/RendererLivingEntity;NAME_TAG_RANGE:F"))
    public float getNameRange(EntityLivingBase entity, double x, double y, double z) {
        return postNameEvent(entity, CLIENT.thePlayer).getRange();
    }

    @Redirect(method = "doRender(Lnet/minecraft/entity/EntityLivingBase;DDDFF)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/GlStateManager;depthMask(Z)V"))
    public void onDepthMask(boolean flag) {
        DepthMaskEvent event = new DepthMaskEvent(flag);
        EventBus.CLIENT.post(event);
        if (!event.isCancelled()) GlStateManager.depthMask(flag);
    }
}
