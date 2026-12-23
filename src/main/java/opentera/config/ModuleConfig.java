package opentera.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ModuleConfig {
    private final String name;
    private final Map<String, ModuleConfigGroup> groups = new LinkedHashMap<>();

    public ModuleConfig(String name) {
        this.name = name;
    }

    public ModuleConfigGroup getOrCreateGroup(String name) {
        return groups.computeIfAbsent(name, ModuleConfigGroup::new);
    }

    public ModuleConfigGroup getGroup(String name) {
        return groups.get(name);
    }

    public List<ModuleConfigGroup> getGroups() {
        return new ArrayList<>(groups.values());
    }

    public boolean hasOptions() {
        for (ModuleConfigGroup group : groups.values()) {
            if (!group.getOptions().isEmpty()) return true;
        }
        return false;
    }

    public String getName() {
        return name;
    }
}
