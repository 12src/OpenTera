package opentera.mixin;

import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.particle.EntityFX;
import opentera.event.EventBus;
import opentera.event.world.ParticleSpawnEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EffectRenderer.class)
public class MixinEffectRenderer {

    @Inject(method = "addEffect", at = @At("HEAD"))
    public void onParticleSpawn(EntityFX effect, CallbackInfo callback) {
        if (effect == null) return;
        EventBus.CLIENT.post(new ParticleSpawnEvent(effect));
    }
}
