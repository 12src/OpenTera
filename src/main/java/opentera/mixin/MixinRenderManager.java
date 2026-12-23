package opentera.mixin;

import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import opentera.event.EventBus;
import opentera.event.render.RenderEntityTicksEvent;
import opentera.game.input.MoveFix;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderManager.class)
public class MixinRenderManager {
    @Unique private float teraPrevRenderYawOffset;
    @Unique private float teraRenderYawOffset;
    @Unique private float teraPrevRotationYawHead;
    @Unique private float teraRotationYawHead;
    @Unique private float teraPrevRotationPitch;
    @Unique private float teraRotationPitch;

    @Redirect(method = "renderEntitySimple", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/RenderManager;renderEntityStatic(Lnet/minecraft/entity/Entity;FZ)Z"))
    public boolean renderWithTicks(RenderManager manager, Entity entity, float ticks, boolean hideDebugBox) {
        RenderEntityTicksEvent event = new RenderEntityTicksEvent(entity);
        event.setPartialTicks(ticks);
        EventBus.CLIENT.post(event);
        return manager.renderEntityStatic(entity, event.getPartialTicks(), hideDebugBox);
    }

    @Inject(method = "renderEntityStatic", at = @At("HEAD"))
    public void applyPose(Entity entity, float ticks, boolean hideDebugBox, CallbackInfoReturnable<Boolean> callback) {
        if (!(entity instanceof EntityPlayerSP) || !(MoveFix.wasActive || MoveFix.active)) return;
        EntityPlayerSP player = (EntityPlayerSP) entity;
        teraPrevRenderYawOffset = player.prevRenderYawOffset;
        teraRenderYawOffset = player.renderYawOffset;
        teraPrevRotationYawHead = player.prevRotationYawHead;
        teraRotationYawHead = player.rotationYawHead;
        teraPrevRotationPitch = player.prevRotationPitch;
        teraRotationPitch = player.rotationPitch;
        player.prevRenderYawOffset = MoveFix.prevBodyYaw;
        player.renderYawOffset = MoveFix.bodyYaw;
        player.prevRotationYawHead = MoveFix.prevHeadYaw;
        player.rotationYawHead = MoveFix.headYaw;
        player.prevRotationPitch = MoveFix.prevPitch;
        player.rotationPitch = MoveFix.pitch;
    }

    @Inject(method = "renderEntityStatic", at = @At("RETURN"))
    public void restorePose(Entity entity, float ticks, boolean hideDebugBox, CallbackInfoReturnable<Boolean> callback) {
        if (!(entity instanceof EntityPlayerSP) || !(MoveFix.wasActive || MoveFix.active)) return;
        EntityPlayerSP player = (EntityPlayerSP) entity;
        player.prevRenderYawOffset = teraPrevRenderYawOffset;
        player.renderYawOffset = teraRenderYawOffset;
        player.prevRotationYawHead = teraPrevRotationYawHead;
        player.rotationYawHead = teraRotationYawHead;
        player.prevRotationPitch = teraPrevRotationPitch;
        player.rotationPitch = teraRotationPitch;
    }
}
