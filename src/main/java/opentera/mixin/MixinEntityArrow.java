package opentera.mixin;

import net.minecraft.entity.projectile.EntityArrow;
import opentera.event.EventBus;
import opentera.event.world.ArrowVelocityEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityArrow.class)
public class MixinEntityArrow {

    @Inject(method = "setVelocity", at = @At("TAIL"))
    public void onArrowVelocity(double x, double y, double z, CallbackInfo callback) {
        EntityArrow arrow = (EntityArrow) (Object) this;
        if (arrow.ticksExisted != 0) return;
        EventBus.CLIENT.post(new ArrowVelocityEvent(arrow));
    }
}
