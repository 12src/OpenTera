package opentera.module.visuals;

import opentera.config.DoubleOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.FovModifierEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.util.ModuleUtils;

public class CustomFov implements Module {
    private DoubleOption speed;
    private DoubleOption slowness;

    @Override
    public String getName() {
        return "CustomFOV";
    }

    @Override
    public Category getCategory() {
        return Category.VISUALS;
    }

    @Override
    public String getDescription() {
        return "Scales how far speed and slowness move the field of view";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        speed = general.addDouble("Speed Multiplier", 0.5, 0, 2, 2, "",
                "How much a raised walk speed widens the field of view");
        slowness = general.addDouble("Slowness Multiplier", 0.5, 0, 2, 2, "",
                "How much a lowered walk speed narrows the field of view");
        ModuleUtils.init(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        ModuleUtils.events().register(this, FovModifierEvent.class, this::modifyFov);
    }

    public void onDisable() {
        ModuleUtils.events().unregister(this);
    }

    public void modifyFov(FovModifierEvent event) {
        float modifier = event.getModifier();
        double multiplier = modifier > 1 ? speed.get() : slowness.get();
        event.setModifier((float) (1 + (modifier - 1) * multiplier));
    }
}
