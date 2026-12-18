package opentera.module;

import opentera.config.ModuleConfig;

public interface Module {
    String getName();

    Category getCategory();

    String getDescription();

    void init(ModuleConfig config);

    default String getSuffix() {
        return null;
    }
}
