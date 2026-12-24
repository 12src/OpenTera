package opentera.mixin;

import com.google.common.collect.Ordering;
import java.util.List;
import net.minecraft.client.gui.GuiPlayerTabOverlay;
import net.minecraft.client.network.NetworkPlayerInfo;
import opentera.event.EventBus;
import opentera.event.gui.TabListEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(GuiPlayerTabOverlay.class)
public class MixinGuiPlayerTabOverlaySort {
    @Redirect(method = "renderPlayerlist", at = @At(value = "INVOKE", remap = false,
            target = "Lcom/google/common/collect/Ordering;sortedCopy(Ljava/lang/Iterable;)Ljava/util/List;"))
    public List<NetworkPlayerInfo> sortTabEntries(Ordering<NetworkPlayerInfo> ordering,
            Iterable<NetworkPlayerInfo> entries) {
        TabListEvent event = new TabListEvent(ordering.sortedCopy(entries));
        EventBus.CLIENT.post(event);
        return event.getEntries();
    }
}
