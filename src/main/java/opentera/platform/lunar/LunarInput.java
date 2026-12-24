package opentera.platform.lunar;

import net.minecraft.client.settings.KeyBinding;

public final class LunarInput {
    private LunarInput() {}

    public static boolean keepSprint(KeyBinding sprint, boolean held) {
        // Lunar restores Toggle Sprint when a screen closes, even if the key is up.
        return held || sprint.isKeyDown();
    }
}
