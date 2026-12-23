package opentera.mixin;

import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.util.ResourceLocation;
import opentera.event.EventBus;
import opentera.event.player.CapeEvent;
import opentera.event.player.SkinEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NetworkPlayerInfo.class)
public class MixinNetworkPlayerInfo {

    @Inject(method = "getLocationCape", at = @At("RETURN"), cancellable = true)
    public void onCape(CallbackInfoReturnable<ResourceLocation> callback) {
        CapeEvent event = new CapeEvent((NetworkPlayerInfo) (Object) this, callback.getReturnValue());
        EventBus.CLIENT.post(event);
        if (event.getCape() != callback.getReturnValue()) callback.setReturnValue(event.getCape());
    }

    @Inject(method = "getLocationSkin", at = @At("RETURN"), cancellable = true)
    public void onSkin(CallbackInfoReturnable<ResourceLocation> callback) {
        SkinEvent event = new SkinEvent((NetworkPlayerInfo) (Object) this, callback.getReturnValue());
        EventBus.CLIENT.post(event);
        if (event.getSkin() != callback.getReturnValue()) callback.setReturnValue(event.getSkin());
    }
}
