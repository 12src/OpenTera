package opentera.mixin;

import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import opentera.event.EventBus;
import opentera.event.render.CameraClipEvent;
import opentera.event.render.CameraTurnEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EntityRenderer.class)
public class MixinEntityRendererCamera {
    @Redirect(method = "orientCamera", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/WorldClient;rayTraceBlocks("
                    + "Lnet/minecraft/util/Vec3;Lnet/minecraft/util/Vec3;)Lnet/minecraft/util/MovingObjectPosition;"))
    public MovingObjectPosition traceCamera(WorldClient world, Vec3 from, Vec3 to) {
        CameraClipEvent event = new CameraClipEvent();
        EventBus.CLIENT.post(event);
        return event.isCancelled() ? null : world.rayTraceBlocks(from, to);
    }

    @Redirect(method = "updateCameraAndRender", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/entity/EntityPlayerSP;setAngles(FF)V"))
    public void turnCamera(EntityPlayerSP player, float yaw, float pitch) {
        CameraTurnEvent event = new CameraTurnEvent(yaw, pitch);
        EventBus.CLIENT.post(event);
        if (!event.isCancelled()) player.setAngles(yaw, pitch);
    }
}
