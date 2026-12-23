package opentera.mixin;

import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import opentera.event.EventBus;
import opentera.event.render.EquippedItemUpdateEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ItemRenderer.class)
public class MixinItemRenderer {

    @Redirect(method = "updateEquippedItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/player/InventoryPlayer;getCurrentItem()Lnet/minecraft/item/ItemStack;"))
    public ItemStack getEquippedStack(InventoryPlayer inventory) {
        EquippedItemUpdateEvent event = new EquippedItemUpdateEvent(inventory.getCurrentItem());
        EventBus.CLIENT.post(event);
        return event.getStack();
    }
}
