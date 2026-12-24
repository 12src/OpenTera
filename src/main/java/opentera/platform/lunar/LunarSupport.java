package opentera.platform.lunar;

import net.minecraft.launchwrapper.Launch;

public final class LunarSupport {
    private LunarSupport() {}

    public static boolean isLoaded() {
        ClassLoader loader = Launch.classLoader;
        if (loader == null) loader = LunarSupport.class.getClassLoader();
        // Current Lunar no longer ships mixins.legacy_bridge_combined.json.
        return loader.getResource("mixins.lunar_lib-core_legacy.json") != null
                || loader.getResource("mixins.legacy_bridge_combined.json") != null
                || loader.getResource("com/moonsworth/lunar/genesis/Genesis.class") != null;
    }
}
