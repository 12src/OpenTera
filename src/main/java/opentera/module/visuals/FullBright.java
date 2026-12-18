package opentera.module.visuals;

import opentera.config.ModuleConfig;
import opentera.event.GammaEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.util.ModuleUtils;

public class FullBright implements Module {
    @Override
    public String getName() {
        return "FullBright";
    }

    @Override
    public Category getCategory() {
        return Category.VISUALS;
    }

    @Override
    public String getDescription() {
        return "Brightens the world so dark areas are fully lit";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleUtils.init(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        ModuleUtils.events().register(this, GammaEvent.class, event -> event.setGamma(100));
    }

    public void onDisable() {
        ModuleUtils.events().unregister(this);
    }
}
