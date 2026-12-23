package opentera.module.combat;

import net.minecraft.client.Minecraft;
import opentera.config.ModuleConfig;
import opentera.event.EventBus;
import opentera.event.input.MouseAction;
import opentera.event.input.MouseActionEvent;
import opentera.mixin.AccessorMinecraft;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public class NoHitDelay implements Module {
    @Override
    public String getName() {
        return "NoHitDelay";
    }

    @Override
    public Category getCategory() {
        return Category.COMBAT;
    }

    @Override
    public String getDescription() {
        return "Removes the cooldown applied to left clicks after a miss";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, MouseActionEvent.class, this::onClick);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
    }

    public void onClick(MouseActionEvent event) {
        if (!event.isCancelled() && event.getAction() == MouseAction.ATTACK) {
            ((AccessorMinecraft) Minecraft.getMinecraft()).setLeftClickCounter(0);
        }
    }
}
