package opentera.mixin;

import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import opentera.event.TooltipEvent;
import opentera.util.ModuleUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public class MixinItemStack {

    @Inject(method = "getTooltip", at = @At("RETURN"))
    public void onTooltip(EntityPlayer player, boolean advanced, CallbackInfoReturnable<List<String>> callback) {
        ModuleUtils.events().post(new TooltipEvent((ItemStack) (Object) this, callback.getReturnValue()));
    }
}
