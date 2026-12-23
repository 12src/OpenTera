package opentera.module;

import java.util.Collections;
import java.util.List;
import opentera.config.Config;
import opentera.config.ConfigStore;
import opentera.config.ModuleConfig;

public final class Modules {
    private static Config config;
    private static ConfigStore store;
    private static List<Module> modules;

    private Modules() {}

    public static void install(Config config, ConfigStore store, List<Module> modules) {
        Modules.config = config;
        Modules.store = store;
        Modules.modules = Collections.unmodifiableList(modules);
    }

    public static List<Module> all() {
        return modules;
    }

    public static Config config() {
        return config;
    }

    public static ConfigStore store() {
        return store;
    }

    public static ModuleConfig settings(Module module) {
        return config.getModule(module.getName());
    }

    public static boolean hasOptions(Module module) {
        ModuleConfig settings = settings(module);
        return settings != null && settings.hasOptions();
    }

    public static Module find(String name) {
        for (Module module : modules) {
            if (module.getName().equalsIgnoreCase(name) && ModuleToggle.enabled(module) != null) return module;
        }
        return null;
    }
}
