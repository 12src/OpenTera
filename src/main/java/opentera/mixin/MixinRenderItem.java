package opentera.mixin;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.item.ItemStack;
import opentera.event.EventBus;
import opentera.event.render.RenderGlintEvent;
import opentera.event.render.RenderItemOverlayEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderItem.class)
public class MixinRenderItem {

    @Inject(method = "renderItemOverlayIntoGUI", at = @At("RETURN"))
    public void onItemOverlay(FontRenderer font, ItemStack stack, int x, int y, String text,
            CallbackInfo callback) {
        EventBus.CLIENT.post(new RenderItemOverlayEvent(font, stack, x, y));
    }

    @Inject(method = "renderEffect", at = @At("HEAD"), cancellable = true)
    public void onItemGlint(IBakedModel model, CallbackInfo callback) {
        RenderGlintEvent event = new RenderGlintEvent();
        EventBus.CLIENT.post(event);
        if (event.isCancelled()) callback.cancel();
    }
}
