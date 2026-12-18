package opentera.mixin;

import com.google.common.collect.Ordering;
import java.util.List;
import net.minecraft.client.gui.GuiPlayerTabOverlay;
import net.minecraft.client.network.NetworkPlayerInfo;
import opentera.event.TabListEvent;
import opentera.event.TabNameEvent;
import opentera.util.ModuleUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GuiPlayerTabOverlay.class)
public class MixinGuiPlayerTabOverlay {

    @Redirect(method = "renderPlayerlist", at = @At(value = "INVOKE",
            target = "Lcom/google/common/collect/Ordering;sortedCopy(Ljava/lang/Iterable;)Ljava/util/List;"))
    public List<NetworkPlayerInfo> sortTabEntries(Ordering<NetworkPlayerInfo> ordering,
            Iterable<NetworkPlayerInfo> entries) {
        TabListEvent event = new TabListEvent(ordering.sortedCopy(entries));
        ModuleUtils.events().post(event);
        return event.getEntries();
    }

    @Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true)
    public void onTabName(NetworkPlayerInfo info, CallbackInfoReturnable<String> callback) {
        TabNameEvent event = new TabNameEvent(info, callback.getReturnValue());
        ModuleUtils.events().post(event);
        if (event.getName() != callback.getReturnValue()) callback.setReturnValue(event.getName());
    }
}
