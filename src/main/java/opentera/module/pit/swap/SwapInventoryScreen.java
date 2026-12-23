package opentera.module.pit.swap;

import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import opentera.game.input.InputUtils;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

final class SwapInventoryScreen extends GuiInventory {
    SwapInventoryScreen(EntityPlayer player) {
        super(player);
        this.allowUserInput = false;
    }

    @Override
    public void handleMouseInput() {
        KeyBinding.setKeyBindState(InputUtils.FIRST_MOUSE_KEY + Mouse.getEventButton(), Mouse.getEventButtonState());
    }

    @Override
    public void handleKeyboardInput() {
        KeyBinding.setKeyBindState(Keyboard.getEventKey(), Keyboard.getEventKeyState());
    }
}
