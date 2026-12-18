package opentera.mixin;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import opentera.event.HighlightTipEvent;
import opentera.util.ModuleUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public class MixinItem {

    @Inject(method = "getHighlightTip", at = @At("RETURN"), cancellable = true, remap = false)
    public void onHighlightTip(ItemStack item, String displayName, CallbackInfoReturnable<String> callback) {
        HighlightTipEvent event = new HighlightTipEvent(item, callback.getReturnValue());
        ModuleUtils.events().post(event);
        callback.setReturnValue(event.getTip());
    }
}
