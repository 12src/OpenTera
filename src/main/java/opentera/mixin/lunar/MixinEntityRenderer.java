package opentera.mixin.lunar;

import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.util.MovingObjectPosition;
import opentera.event.EventBus;
import opentera.event.render.CameraClipEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = EntityRenderer.class, priority = 100)
public class MixinEntityRenderer {
    // Lunar owns the ray trace. Only change the hit that limits the camera distance.
    @ModifyVariable(method = "orientCamera", at = @At(value = "STORE", ordinal = 0), ordinal = 0, require = 1)
    private MovingObjectPosition traceCamera(MovingObjectPosition hit) {
        CameraClipEvent event = new CameraClipEvent();
        EventBus.CLIENT.post(event);
        return event.isCancelled() ? null : hit;
    }
}
