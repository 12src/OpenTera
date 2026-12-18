package opentera.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import opentera.event.HotbarScrollEvent;
import opentera.util.ModuleUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryPlayer.class)
public class MixinInventoryPlayer {
    @Unique
    private static final Minecraft CLIENT = Minecraft.getMinecraft();

    @Shadow
    public EntityPlayer player;

    @Inject(method = "changeCurrentItem", at = @At("HEAD"), cancellable = true)
    public void onHotbarScroll(int direction, CallbackInfo callback) {
        if (player != CLIENT.thePlayer) return;
        HotbarScrollEvent event = new HotbarScrollEvent(direction);
        ModuleUtils.events().post(event);
        if (event.isCancelled()) callback.cancel();
    }
}
