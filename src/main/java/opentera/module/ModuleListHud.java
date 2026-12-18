package opentera.module;

import opentera.config.Anchor;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.ui.ModuleListWidget;
import opentera.ui.WidgetUtils;
import opentera.util.ModuleUtils;

public class ModuleListHud implements Module {
    private ModuleListWidget widget;

    @Override
    public String getName() {
        return "ModuleListHUD";
    }

    @Override
    public Category getCategory() {
        return Category.CLIENT;
    }

    @Override
    public String getDescription() {
        return "Shows the watermark and the list of enabled modules over the game";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup group = config.getOrCreateGroup("General");
        widget = new ModuleListWidget(
                group.addBoolean("Show Watermark", true, "Whether to draw the tera watermark"),
                group.addBoolean("Show Modules", true, "Whether to draw the list of enabled modules"));
        WidgetUtils.register(config, group, widget, null, null, Anchor.TOP_RIGHT, -18, 16, true);
        ModuleUtils.init(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        WidgetUtils.show(widget);
    }

    public void onDisable() {
        WidgetUtils.hide(widget);
    }
}
