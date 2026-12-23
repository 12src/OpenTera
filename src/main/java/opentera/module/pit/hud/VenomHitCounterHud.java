package opentera.module.pit.hud;

import net.minecraft.client.Minecraft;
import opentera.config.Anchor;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.module.pit.tracking.VenomTimer;
import opentera.ui.WidgetUtils;

public final class VenomHitCounterHud implements Module {
    private final VenomTimer timer;

    public VenomHitCounterHud(VenomTimer timer) {
        this.timer = timer;
    }

    @Override
    public String getName() {
        return "VenomHitCounterHUD";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Shows how many hits your Combo: Venom has landed and how long they still count for";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        BooleanOption showLabel = general.addBoolean("Show Label", false,
                "Whether the VENOM label is drawn beside the counter");
        BooleanOption vanilla = general.addBoolean("Vanilla Font", true,
                "Whether to draw the venom hit counter with Minecraft's own font");
        VenomHitCounterWidget widget = new VenomHitCounterWidget(timer, showLabel, vanilla);
        WidgetUtils.register(config, general, widget, "Health", Anchor.BOTTOM_CENTER, Anchor.TOP_CENTER, 0, 8, true);
        ModuleToggle.register(config, true, 0, () -> WidgetUtils.show(widget), () -> WidgetUtils.hide(widget));
    }
}
