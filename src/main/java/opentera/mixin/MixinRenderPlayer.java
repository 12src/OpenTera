package opentera.mixin;

import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.RenderPlayer;
import opentera.event.RenderPlayerEndEvent;
import opentera.event.RenderPlayerStartEvent;
import opentera.util.ModuleUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderPlayer.class)
public class MixinRenderPlayer {

    @Inject(method = "doRender(Lnet/minecraft/client/entity/AbstractClientPlayer;DDDFF)V", at = @At("HEAD"))
    public void onRenderPlayerStart(AbstractClientPlayer player, double x, double y, double z, float entityYaw,
            float partialTicks, CallbackInfo callback) {
        ModuleUtils.events().post(new RenderPlayerStartEvent(player));
    }

    @Inject(method = "doRender(Lnet/minecraft/client/entity/AbstractClientPlayer;DDDFF)V", at = @At("RETURN"))
    public void onRenderPlayerEnd(AbstractClientPlayer player, double x, double y, double z, float entityYaw,
            float partialTicks, CallbackInfo callback) {
        ModuleUtils.events().post(new RenderPlayerEndEvent(player));
    }
}
