package opentera.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import opentera.event.FovModifierEvent;
import opentera.util.ModuleUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public class MixinAbstractClientPlayer {
    @Unique
    private static final Minecraft CLIENT = Minecraft.getMinecraft();

    @Inject(method = "getFovModifier", at = @At("RETURN"), cancellable = true)
    public void modifyFov(CallbackInfoReturnable<Float> callback) {
        if (CLIENT.thePlayer != (Object) this) return;
        FovModifierEvent event = new FovModifierEvent(callback.getReturnValue());
        ModuleUtils.events().post(event);
        callback.setReturnValue(event.getModifier());
    }
}
