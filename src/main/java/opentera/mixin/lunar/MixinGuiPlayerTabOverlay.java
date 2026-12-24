package opentera.mixin.lunar;

import java.util.List;
import net.minecraft.client.gui.GuiPlayerTabOverlay;
import net.minecraft.client.network.NetworkPlayerInfo;
import opentera.event.EventBus;
import opentera.event.gui.TabListEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = GuiPlayerTabOverlay.class, priority = 100)
public class MixinGuiPlayerTabOverlay {
    // Lunar replaces sortedCopy. Use its result before the list is trimmed for display.
    @ModifyVariable(method = "renderPlayerlist", at = @At(value = "STORE", ordinal = 0), ordinal = 0)
    private List<NetworkPlayerInfo> sortTabEntries(List<NetworkPlayerInfo> entries) {
        TabListEvent event = new TabListEvent(entries);
        EventBus.CLIENT.post(event);
        return event.getEntries();
    }
}
