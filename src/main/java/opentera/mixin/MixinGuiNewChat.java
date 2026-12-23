package opentera.mixin;

import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.util.IChatComponent;
import opentera.event.EventBus;
import opentera.event.gui.ChatLineEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(GuiNewChat.class)
public class MixinGuiNewChat {

    @Redirect(method = "drawChat", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/IChatComponent;getFormattedText()Ljava/lang/String;"))
    public String formatChatLine(IChatComponent component) {
        ChatLineEvent event = new ChatLineEvent(component.getFormattedText());
        EventBus.CLIENT.post(event);
        return event.getText();
    }
}
