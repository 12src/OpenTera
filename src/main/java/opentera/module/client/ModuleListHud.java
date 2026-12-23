package opentera.module.client;

import opentera.config.Anchor;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.ui.WidgetUtils;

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
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        WidgetUtils.show(widget);
    }

    public void onDisable() {
        WidgetUtils.hide(widget);
    }
}
