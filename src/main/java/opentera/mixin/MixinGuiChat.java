package opentera.mixin;

import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiTextField;
import opentera.event.EventBus;
import opentera.event.render.RenderChatEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiChat.class)
public class MixinGuiChat {
    @Shadow
    protected GuiTextField inputField;

    @Inject(method = "drawScreen", at = @At("RETURN"))
    public void onRenderChat(int mouseX, int mouseY, float partialTicks, CallbackInfo callback) {
        EventBus.CLIENT.post(new RenderChatEvent(inputField.getText()));
    }
}
