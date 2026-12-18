package opentera.module.visuals;

import opentera.config.Anchor;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.module.Category;
import opentera.module.Module;
import opentera.ui.HealthWidget;
import opentera.ui.WidgetUtils;
import opentera.util.ModuleUtils;

public class HealthHud implements Module {
    private HealthWidget widget;

    @Override
    public String getName() {
        return "HealthHUD";
    }

    @Override
    public Category getCategory() {
        return Category.VISUALS;
    }

    @Override
    public String getDescription() {
        return "Shows your health just below the crosshair";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup group = config.getOrCreateGroup("General");
        BooleanOption halve = group.addBoolean("Halve Health", false,
                "Whether the health readout counts hearts rather than half hearts");
        BooleanOption vanilla = group.addBoolean("Vanilla Font", true,
                "Whether to draw your health with Minecraft's own font");
        widget = new HealthWidget(halve, vanilla);
        WidgetUtils.register(config, group, widget, null, null, Anchor.CENTER, 0, 40, true);
        ModuleUtils.init(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        WidgetUtils.show(widget);
    }

    public void onDisable() {
        WidgetUtils.hide(widget);
    }
}
