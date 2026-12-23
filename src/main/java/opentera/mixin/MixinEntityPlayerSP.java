package opentera.mixin;

import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import opentera.event.EventBus;
import opentera.event.gui.ScreenCloseEvent;
import opentera.event.player.PlayerRotateEvent;
import opentera.event.player.PlayerTickEndEvent;
import opentera.event.player.PlayerTickStartEvent;
import opentera.event.render.CameraDetachEvent;
import opentera.game.input.MoveFix;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityPlayerSP.class)
public class MixinEntityPlayerSP {
    @Shadow private float lastReportedYaw;
    @Shadow private float lastReportedPitch;
    @Unique private boolean rotated;

    private boolean isCameraDetached() {
        CameraDetachEvent event = new CameraDetachEvent();
        EventBus.CLIENT.post(event);
        return event.isDetached();
    }

    @Inject(method = "closeScreen", at = @At("HEAD"), cancellable = true)
    public void onCloseScreen(CallbackInfo callback) {
        ScreenCloseEvent event = new ScreenCloseEvent();
        EventBus.CLIENT.post(event);
        if (event.isCancelled()) callback.cancel();
    }

    @Inject(method = "onUpdate", at = @At("HEAD"))
    public void onTickStart(CallbackInfo callback) {
        EventBus.CLIENT.post(new PlayerTickStartEvent());
    }

    @Inject(method = "onUpdate", at = @At("TAIL"))
    public void onTickEnd(CallbackInfo callback) {
        EventBus.CLIENT.post(new PlayerTickEndEvent());
    }

    @Inject(method = "onUpdate", at = @At("HEAD"))
    public void prepareRotation(CallbackInfo callback) {
        EntityPlayerSP player = (EntityPlayerSP) (Object) this;
        PlayerRotateEvent event = new PlayerRotateEvent(player.rotationYaw, player.rotationPitch,
                lastReportedYaw, lastReportedPitch);
        if (player.worldObj.isBlockLoaded(new BlockPos(player.posX, 0, player.posZ))) {
            EventBus.CLIENT.post(event);
            if (Math.abs(event.getYaw() - lastReportedYaw) > 180) {
                float yaw = MathHelper.wrapAngleTo180_float(event.getYaw() - lastReportedYaw) + lastReportedYaw;
                player.prevRenderArmYaw = player.renderArmYaw = player.prevRotationYaw = player.rotationYaw = yaw;
            }
        }
        MoveFix.update(player, event);
        rotated = event.isRotated();
    }

    @Inject(method = "onUpdate", at = @At(value = "INVOKE_ASSIGN",
            target = "Lnet/minecraft/client/entity/EntityPlayerSP;isRiding()Z"))
    public void applyRotation(CallbackInfo callback) {
        if (!rotated) return;
        EntityPlayerSP player = (EntityPlayerSP) (Object) this;
        player.rotationYaw = MoveFix.reportedYaw;
        player.rotationPitch = MoveFix.reportedPitch;
    }

    @Inject(method = "onUpdate", at = @At("RETURN"))
    public void restoreRotation(CallbackInfo callback) {
        if (!rotated) return;
        rotated = false;
        EntityPlayerSP player = (EntityPlayerSP) (Object) this;
        lastReportedYaw = MoveFix.reportedYaw;
        lastReportedPitch = MoveFix.reportedPitch;
        player.prevRotationYaw = player.rotationYaw = MoveFix.cameraYaw;
        player.prevRotationPitch = player.rotationPitch = MoveFix.cameraPitch;
        player.prevRenderArmYaw = player.rotationYaw - (player.renderArmYaw - player.prevRenderArmYaw) * 2;
        player.renderArmYaw = player.rotationYaw;
    }

    @Inject(method = "isUser", at = @At("HEAD"), cancellable = true)
    public void onIsUser(CallbackInfoReturnable<Boolean> callback) {
        if (isCameraDetached()) callback.setReturnValue(false);
    }

    @Inject(method = "isCurrentViewEntity", at = @At("HEAD"), cancellable = true)
    public void onCurrentView(CallbackInfoReturnable<Boolean> callback) {
        if (isCameraDetached()) callback.setReturnValue(true);
    }
}
