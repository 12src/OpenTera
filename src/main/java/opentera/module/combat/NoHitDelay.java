package opentera.module.combat;

import net.minecraft.client.Minecraft;
import opentera.config.ModuleConfig;
import opentera.event.MouseAction;
import opentera.event.MouseActionEvent;
import opentera.mixin.AccessorMinecraft;
import opentera.module.Category;
import opentera.module.Module;
import opentera.util.ModuleUtils;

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
        ModuleUtils.init(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        ModuleUtils.events().register(this, MouseActionEvent.class, this::onClick);
    }

    public void onDisable() {
        ModuleUtils.events().unregister(this);
    }

    public void onClick(MouseActionEvent event) {
        if (!event.isCancelled() && event.getAction() == MouseAction.ATTACK) {
            ((AccessorMinecraft) Minecraft.getMinecraft()).setLeftClickCounter(0);
        }
    }
}
