package opentera.mixin;

import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import opentera.game.input.MoveFix;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityLivingBase.class)
public class MixinEntityLivingBase {
    @Unique
    private float teraCameraYaw;

    @Inject(method = "moveEntityWithHeading", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/EntityLivingBase;moveFlying(FFF)V"))
    public void beforeMove(float strafe, float forward, CallbackInfo callback) {
        applyReportedYaw();
    }

    @Inject(method = "moveEntityWithHeading", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/EntityLivingBase;moveFlying(FFF)V", shift = At.Shift.AFTER))
    public void afterMove(float strafe, float forward, CallbackInfo callback) {
        restoreCameraYaw();
    }

    @Inject(method = "jump", at = @At("HEAD"))
    public void beforeJump(CallbackInfo callback) {
        applyReportedYaw();
    }

    @Inject(method = "jump", at = @At("RETURN"))
    public void afterJump(CallbackInfo callback) {
        restoreCameraYaw();
    }

    @Unique
    private void applyReportedYaw() {
        Entity entity = (Entity) (Object) this;
        if (!MoveFix.active || !(entity instanceof EntityPlayerSP)) return;
        teraCameraYaw = entity.rotationYaw;
        entity.rotationYaw = MoveFix.reportedYaw;
    }

    @Unique
    private void restoreCameraYaw() {
        Entity entity = (Entity) (Object) this;
        if (MoveFix.active && entity instanceof EntityPlayerSP) entity.rotationYaw = teraCameraYaw;
    }
}
