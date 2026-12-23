package opentera.mixin;

import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import opentera.event.EventBus;
import opentera.event.render.RenderEntityEvent;
import opentera.event.render.RenderLabelEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Render.class)
public class MixinRender {

    @Inject(method = "renderLivingLabel", at = @At("HEAD"), cancellable = true)
    public void onRenderLabel(Entity entity, String text, double x, double y, double z, int maxDistance,
            CallbackInfo callback) {
        RenderLabelEvent event = new RenderLabelEvent(entity, text, x, y, z, maxDistance);
        EventBus.CLIENT.post(event);
        if (event.isCancelled()) callback.cancel();
    }

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    public void onShouldRender(Entity entity, ICamera camera, double camX, double camY, double camZ,
            CallbackInfoReturnable<Boolean> callback) {
        RenderEntityEvent event = new RenderEntityEvent(entity);
        EventBus.CLIENT.post(event);
        if (event.isCancelled()) callback.setReturnValue(false);
    }
}
