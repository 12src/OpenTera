package opentera.mixin;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.inventory.IInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiChest.class)
public class MixinGuiChest {
    @Unique
    static final int STASH_BUTTON_ID = 1_603_493_516;

    @Unique
    private boolean initialized;

    @Shadow
    private IInventory lowerChestInventory;

    @Inject(method = "drawGuiContainerForegroundLayer", at = @At("HEAD"))
    public void addStashButton(int mouseX, int mouseY, CallbackInfo callback) {
        if (initialized) return;
        initialized = true;
        if (!lowerChestInventory.getDisplayName().getUnformattedText().equals("You                  Other")) return;
        ((AccessorGuiScreen) this).getButtonList().add(new GuiButton(STASH_BUTTON_ID, 10, 10, "Do /stash"));
    }
}
