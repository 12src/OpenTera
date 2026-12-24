package opentera.mixin;

import net.minecraft.client.gui.GuiPlayerTabOverlay;
import net.minecraft.client.network.NetworkPlayerInfo;
import opentera.event.EventBus;
import opentera.event.gui.TabNameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GuiPlayerTabOverlay.class)
public class MixinGuiPlayerTabOverlay {

    @Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true)
    public void onTabName(NetworkPlayerInfo info, CallbackInfoReturnable<String> callback) {
        TabNameEvent event = new TabNameEvent(info, callback.getReturnValue());
        EventBus.CLIENT.post(event);
        if (event.getName() != callback.getReturnValue()) callback.setReturnValue(event.getName());
    }
}
