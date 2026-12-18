package opentera.module.pit;

import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

final class SwapInventoryScreen extends GuiInventory {
    // Minecraft binds mouse buttons at key codes -100 + button.
    private static final int MOUSE_BUTTON_KEY_OFFSET = 100;

    SwapInventoryScreen(EntityPlayer player) {
        super(player);
        this.allowUserInput = false;
    }

    @Override
    public void handleMouseInput() {
        KeyBinding.setKeyBindState(Mouse.getEventButton() - MOUSE_BUTTON_KEY_OFFSET,
                Mouse.getEventButtonState());
    }

    @Override
    public void handleKeyboardInput() {
        KeyBinding.setKeyBindState(Keyboard.getEventKey(), Keyboard.getEventKeyState());
    }
}
