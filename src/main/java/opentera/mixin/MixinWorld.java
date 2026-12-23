package opentera.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import opentera.event.EventBus;
import opentera.event.world.EntityUpdateEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(World.class)
public class MixinWorld {

    @Inject(method = "updateEntityWithOptionalForce", at = @At("HEAD"), cancellable = true)
    public void onEntityUpdate(Entity entity, boolean force, CallbackInfo callback) {
        EntityUpdateEvent event = new EntityUpdateEvent(entity);
        EventBus.CLIENT.post(event);
        if (event.isCancelled()) callback.cancel();
    }
}
