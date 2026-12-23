package opentera.module.visuals;

import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.event.EventBus;
import opentera.event.render.HurtCameraEffectEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public class NoHurtCam implements Module {
    private IntOption strength;

    @Override
    public String getName() {
        return "NoHurtCam";
    }

    @Override
    public Category getCategory() {
        return Category.VISUALS;
    }

    @Override
    public String getDescription() {
        return "Removes or weakens the camera shake when taking damage";
    }

    @Override
    public void init(ModuleConfig config) {
        strength = config.getOrCreateGroup("General").addInt("Strength", 0, 0, 100, "%",
                "How much of the vanilla camera shake remains");
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, HurtCameraEffectEvent.class, this::modifyStrength);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
    }

    public void modifyStrength(HurtCameraEffectEvent event) {
        event.setStrength(strength.get() / 100f);
    }
}
