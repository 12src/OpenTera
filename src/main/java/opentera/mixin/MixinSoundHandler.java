package opentera.mixin;

import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SoundHandler;
import opentera.event.SoundPlayEvent;
import opentera.util.ModuleUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SoundHandler.class)
public class MixinSoundHandler {

    @Inject(method = "playSound", at = @At("HEAD"), cancellable = true)
    public void onSoundPlay(ISound sound, CallbackInfo callback) {
        SoundPlayEvent event = new SoundPlayEvent(sound);
        ModuleUtils.events().post(event);
        if (event.isCancelled()) callback.cancel();
    }
}
