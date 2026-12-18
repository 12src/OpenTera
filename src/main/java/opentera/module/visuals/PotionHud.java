package opentera.module.visuals;

import opentera.config.Anchor;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.module.Category;
import opentera.module.Module;
import opentera.ui.PotionWidget;
import opentera.ui.WidgetUtils;
import opentera.util.ModuleUtils;

public class PotionHud implements Module {
    private PotionWidget widget;

    @Override
    public String getName() {
        return "PotionHUD";
    }

    @Override
    public Category getCategory() {
        return Category.VISUALS;
    }

    @Override
    public String getDescription() {
        return "Shows the potion effects you are under and how long each one has left";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup group = config.getOrCreateGroup("General");
        BooleanOption vanilla = group.addBoolean("Vanilla Font", true,
                "Whether to draw the potion timers with Minecraft's own font");
        widget = new PotionWidget(vanilla);
        WidgetUtils.register(config, group, widget, "Perk", Anchor.BOTTOM_LEFT, Anchor.TOP_LEFT, 0, 16, true);
        ModuleUtils.init(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        WidgetUtils.show(widget);
    }

    public void onDisable() {
        WidgetUtils.hide(widget);
    }
}
