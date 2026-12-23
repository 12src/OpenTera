package opentera.mixin;

import com.google.common.base.Predicate;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import opentera.event.EventBus;
import opentera.event.player.PickEntityEvent;
import opentera.event.render.CameraClipEvent;
import opentera.event.render.CameraDetachEvent;
import opentera.event.render.CameraTurnEvent;
import opentera.event.render.GammaEvent;
import opentera.event.render.HurtCameraEffectEvent;
import opentera.event.render.RenderHudEvent;
import opentera.event.render.RenderWorldEvent;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public class MixinEntityRenderer {
    @Shadow private Minecraft mc;

    @Redirect(method = "hurtCameraEffect", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/GlStateManager;rotate(FFFF)V"))
    public void rotateHurtCamera(float angle, float x, float y, float z) {
        if (z == 0) {
            GlStateManager.rotate(angle, x, y, z);
            return;
        }
        HurtCameraEffectEvent event = new HurtCameraEffectEvent();
        EventBus.CLIENT.post(event);
        GlStateManager.rotate(angle * event.getStrength(), x, y, z);
    }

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

    @Inject(method = "updateCameraAndRender", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiIngame;renderGameOverlay(F)V", shift = At.Shift.AFTER))
    public void afterHud(float partialTicks, long nanoTime, CallbackInfo callback) {
        EventBus.CLIENT.post(new RenderHudEvent(partialTicks));
    }

    @Inject(method = "renderWorldPass", at = @At(value = "INVOKE_STRING",
            target = "Lnet/minecraft/profiler/Profiler;endStartSection(Ljava/lang/String;)V", args = "ldc=hand"))
    public void beforeHand(int pass, float partialTicks, long finishTimeNano, CallbackInfo callback) {
        EventBus.CLIENT.post(new RenderWorldEvent(partialTicks));
    }

    @Redirect(method = "updateLightmap", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/settings/GameSettings;gammaSetting:F", opcode = Opcodes.GETFIELD), require = 0)
    public float modifyGamma(GameSettings settings) {
        GammaEvent event = new GammaEvent(settings.gammaSetting);
        EventBus.CLIENT.post(event);
        return event.getGamma();
    }

    @Redirect(method = "getMouseOver", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/WorldClient;getEntitiesInAABBexcluding("
                    + "Lnet/minecraft/entity/Entity;Lnet/minecraft/util/AxisAlignedBB;"
                    + "Lcom/google/common/base/Predicate;)Ljava/util/List;"))
    public List<Entity> pickEntities(WorldClient world, Entity excluded, AxisAlignedBB bounds,
            Predicate<? super Entity> filter) {
        PickEntityEvent event = new PickEntityEvent(world.getEntitiesInAABBexcluding(excluded, bounds, filter));
        EventBus.CLIENT.post(event);
        return event.getEntities();
    }

    @Inject(method = "getMouseOver", at = @At("TAIL"))
    public void clearDetachedTarget(float partialTicks, CallbackInfo callback) {
        Entity camera = mc.getRenderViewEntity();
        if (camera == null) return;
        CameraDetachEvent event = new CameraDetachEvent();
        EventBus.CLIENT.post(event);
        if (!event.isDetached()) return;
        Vec3 eyes = camera.getPositionEyes(partialTicks);
        mc.pointedEntity = null;
        mc.objectMouseOver = new MovingObjectPosition(MovingObjectPosition.MovingObjectType.MISS,
                eyes, null, new BlockPos(eyes));
    }
}
