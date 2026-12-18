package opentera.mixin;

import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ItemRenderer.class)
public interface AccessorItemRenderer {
    @Accessor(value = "itemToRender")
    void setItemToRender(ItemStack stack);
}
