package opentera.mixin.lunar;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import opentera.event.EventBus;
import opentera.event.render.CameraTurnEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Entity.class, priority = 100)
public class MixinEntity {
    // Lunar redirects both setAngles calls in EntityRenderer.
    @Inject(method = "setAngles", at = @At("HEAD"), cancellable = true)
    private void turnCamera(float yaw, float pitch, CallbackInfo callback) {
        if ((Object) this != Minecraft.getMinecraft().thePlayer) return;
        CameraTurnEvent event = new CameraTurnEvent(yaw, pitch);
        EventBus.CLIENT.post(event);
        if (event.isCancelled()) callback.cancel();
    }
}
