package opentera.mixin;

import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.client.ForgeHooksClient;
import opentera.event.EventBus;
import opentera.event.render.RenderScreenEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ForgeHooksClient.class)
public class MixinForgeHooksClient {

    @Inject(method = "drawScreen", at = @At("HEAD"), cancellable = true, remap = false)
    private static void onDrawScreen(GuiScreen screen, int mouseX, int mouseY, float partialTicks,
            CallbackInfo callback) {
        RenderScreenEvent event = new RenderScreenEvent(screen);
        EventBus.CLIENT.post(event);
        if (event.isCancelled()) callback.cancel();
    }
}
