package opentera.mixin;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Slot;
import opentera.event.EventBus;
import opentera.event.gui.SlotClickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiContainer.class)
public class MixinGuiContainer {

    @Inject(method = "handleMouseClick", at = @At("HEAD"), cancellable = true)
    public void onSlotClick(Slot slot, int slotId, int button, int mode, CallbackInfo callback) {
        SlotClickEvent event = new SlotClickEvent(slot, slotId, button, mode);
        EventBus.CLIENT.post(event);
        if (event.isCancelled()) callback.cancel();
    }
}
