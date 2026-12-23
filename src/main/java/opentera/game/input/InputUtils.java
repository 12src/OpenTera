package opentera.game.input;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

public class InputUtils {
    // Minecraft numbers mouse keys from -100. LWJGL numbers the same buttons from zero.
    public static final int FIRST_MOUSE_KEY = -100;
    private static final Minecraft client = Minecraft.getMinecraft();

    public static boolean isDown(int code) {
        if (code < 0) return Mouse.isButtonDown(code - FIRST_MOUSE_KEY);
        return code != 0 && Keyboard.isKeyDown(code);
    }

    public static void updateMovementKeys() {
        GameSettings settings = client.gameSettings;
        KeyBinding[] movementKeys = {
                settings.keyBindForward, settings.keyBindBack, settings.keyBindLeft, settings.keyBindRight,
                settings.keyBindJump, settings.keyBindSneak, settings.keyBindSprint
        };
        for (KeyBinding binding : movementKeys) {
            KeyBinding.setKeyBindState(binding.getKeyCode(), isDown(binding.getKeyCode()));
        }
    }
}
