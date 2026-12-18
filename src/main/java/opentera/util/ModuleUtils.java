package opentera.util;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import opentera.config.BooleanOption;
import opentera.config.Config;
import opentera.config.ConfigStore;
import opentera.config.KeybindOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.config.OptionType;
import opentera.event.ClientTickStartEvent;
import opentera.event.EventBus;
import opentera.module.Module;

public class ModuleUtils {
    private static Config config;
    private static ConfigStore store;
    private static List<? extends Module> modules;
    private static EventBus events = new EventBus();
    private static Supplier<Stream<List<Integer>>> macroKeys;
    private static Supplier<Stream<List<Integer>>> swapKeys;

    public static void connect(Config config, List<? extends Module> modules, EventBus events,
            Supplier<Stream<List<Integer>>> macroKeys, Supplier<Stream<List<Integer>>> swapKeys) {
        connect(config, new ConfigStore(), modules, events, macroKeys, swapKeys);
    }

    public static void connect(Config config, ConfigStore store, List<? extends Module> modules, EventBus events,
            Supplier<Stream<List<Integer>>> macroKeys, Supplier<Stream<List<Integer>>> swapKeys) {
        ModuleUtils.config = config;
        ModuleUtils.store = store;
        ModuleUtils.modules = modules;
        ModuleUtils.events = events;
        ModuleUtils.macroKeys = macroKeys;
        ModuleUtils.swapKeys = swapKeys;
    }

    public static List<? extends Module> modules() {
        return modules;
    }

    public static Config config() {
        return config;
    }

    public static ConfigStore store() {
        return store;
    }

    public static EventBus events() {
        return events;
    }

    public static void addKeybind(KeybindOption binding, Runnable action) {
        AtomicBoolean held = new AtomicBoolean();
        events.register(binding, ClientTickStartEvent.class, tick -> {
            boolean down = Minecraft.getMinecraft().currentScreen == null && binding.isDown();
            if (down && !held.get() && !isShadowed(binding.getKeys())) action.run();
            held.set(down);
        });
    }

    private static Stream<List<Integer>> allKeybinds() {
        Stream<List<Integer>> options = config.getModules().stream()
                .flatMap(module -> module.getGroups().stream())
                .flatMap(group -> group.getOptions(OptionType.KEYBIND).stream()
                        .map(name -> group.getKeybind(name).getKeys()));
        return Stream.concat(options, Stream.concat(macroKeys.get(), swapKeys.get()));
    }

    public static boolean isShadowed(List<Integer> keys) {
        return allKeybinds().anyMatch(other -> other.size() > keys.size()
                && other.containsAll(keys) && KeybindOption.isDown(other));
    }

    public static void init(ModuleConfig module, boolean preset, int key, Runnable onEnable, Runnable onDisable) {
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
        addKeybind(binding, () -> enabled.set(!enabled.get()));
        if (enabled.get()) onEnable.run();
    }

    private static ModuleConfigGroup group(Module module, String name) {
        ModuleConfig settings = config.getModule(module.getName());
        return settings == null ? null : settings.getGroup(name);
    }

    public static boolean hasOptions(ModuleConfig module) {
        if (module == null) return false;
        for (ModuleConfigGroup group : module.getGroups()) {
            if (!group.getTypes().isEmpty()) return true;
        }
        return false;
    }

    public static boolean hasOptions(Module module) {
        return hasOptions(config.getModule(module.getName()));
    }

    public static BooleanOption enabled(Module module) {
        ModuleConfigGroup group = group(module, null);
        return group == null ? null : group.getBoolean("Enabled");
    }

    public static KeybindOption keybind(Module module) {
        ModuleConfigGroup group = group(module, "Binding");
        return group == null ? null : group.getKeybind("Keybind");
    }

    public static BooleanOption visible(Module module) {
        ModuleConfigGroup group = group(module, "Visibility");
        return group == null ? null : group.getBoolean("Visible");
    }

    public static Module find(String name) {
        return modules.stream().filter(module -> module.getName().equalsIgnoreCase(name))
                .filter(module -> enabled(module) != null).findAny().orElse(null);
    }
}
