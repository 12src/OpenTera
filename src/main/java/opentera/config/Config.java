package opentera.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Config {
    private final Map<String, ModuleConfig> modules = new LinkedHashMap<>();

    public ModuleConfig getOrCreateModule(String name) {
        return modules.computeIfAbsent(name, ModuleConfig::new);
    }

    public ModuleConfig getModule(String name) {
        return modules.get(name);
    }

    public List<ModuleConfig> getModules() {
        return new ArrayList<>(modules.values());
    }
}
