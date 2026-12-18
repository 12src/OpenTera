package opentera.mixin;

import net.minecraft.client.audio.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SoundManager.class)
public class MixinSoundManager {
    @Unique
    private boolean paused;

    @Inject(method = "pauseAllSounds", at = @At("HEAD"))
    public void onPauseSounds(CallbackInfo callback) {
        paused = true;
    }

    @Inject(method = "resumeAllSounds", at = @At("HEAD"), cancellable = true)
    public void onResumeSounds(CallbackInfo callback) {
        if (!paused) callback.cancel();
        else paused = false;
    }
}
