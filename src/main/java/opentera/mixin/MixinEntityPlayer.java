package opentera.mixin;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.IChatComponent;
import opentera.event.EventBus;
import opentera.event.player.DisplayNameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityPlayer.class)
public class MixinEntityPlayer {

    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    public void onDisplayName(CallbackInfoReturnable<IChatComponent> callback) {
        EntityPlayer player = (EntityPlayer) (Object) this;
        if (!player.worldObj.isRemote) return;
        DisplayNameEvent event = new DisplayNameEvent(player, callback.getReturnValue());
        EventBus.CLIENT.post(event);
        if (event.getName() != callback.getReturnValue()) callback.setReturnValue(event.getName());
    }
}
