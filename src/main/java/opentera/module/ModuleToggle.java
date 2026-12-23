package opentera.module;

import opentera.config.BooleanOption;
import opentera.config.KeybindOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.config.Option;

public final class ModuleToggle {
    private ModuleToggle() {}

    public static void register(ModuleConfig module, boolean preset, int key, Runnable onEnable, Runnable onDisable) {
        BooleanOption enabled = module.getOrCreateGroup(null).addBoolean("Enabled", preset,
                "Whether the module is enabled or not");
        enabled.observe(value -> {
            if (value) onEnable.run();
            else onDisable.run();
        });
        module.getOrCreateGroup("Visibility").addBoolean("Visible", !preset,
                "Whether the module is visible in the module list");
        KeybindOption binding = module.getOrCreateGroup("Binding").addKeybind("Keybind", key,
                "Key that toggles the module");
        KeyBindings.bind(binding, () -> enabled.set(!enabled.get()));
        if (enabled.get()) onEnable.run();
    }

    private static <T extends Option> T option(Module module, String groupName, String name, Class<T> type) {
        ModuleConfig settings = Modules.settings(module);
        if (settings == null) return null;
        ModuleConfigGroup group = settings.getGroup(groupName);
        return group == null ? null : group.get(name, type);
    }

    public static BooleanOption enabled(Module module) {
        return option(module, null, "Enabled", BooleanOption.class);
    }

    public static KeybindOption keybind(Module module) {
        return option(module, "Binding", "Keybind", KeybindOption.class);
    }

    public static BooleanOption visible(Module module) {
        return option(module, "Visibility", "Visible", BooleanOption.class);
    }
}
