package opentera.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import opentera.game.pit.PitUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiScreen.class)
public class MixinGuiScreen {
    @Shadow
    public Minecraft mc;

    @Inject(method = "actionPerformed", at = @At("HEAD"))
    public void onStashClick(GuiButton button, CallbackInfo callback) {
        if (button.id == PitUtils.STASH_BUTTON_ID) mc.thePlayer.sendChatMessage("/stash");
    }
}
