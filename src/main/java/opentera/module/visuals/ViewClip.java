package opentera.module.visuals;

import opentera.config.ModuleConfig;
import opentera.event.CameraClipEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.util.ModuleUtils;

public class ViewClip implements Module {
    @Override
    public String getName() {
        return "ViewClip";
    }

    @Override
    public Category getCategory() {
        return Category.VISUALS;
    }

    @Override
    public String getDescription() {
        return "Lets the third-person camera pass through blocks";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleUtils.init(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        ModuleUtils.events().register(this, CameraClipEvent.class, event -> event.setCancelled(true));
    }

    public void onDisable() {
        ModuleUtils.events().unregister(this);
    }
}
