package opentera.module.pit;

import net.minecraft.util.EnumChatFormatting;
import opentera.config.BooleanOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.gui.HighlightTipEvent;
import opentera.event.render.RenderHighlightTipEvent;
import opentera.game.pit.PitMysticItem;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public class BetterTooltip implements Module {
    private BooleanOption showWeak;
    private BooleanOption showLevels;
    private IntOption offset;

    @Override
    public String getName() {
        return "BetterTooltip";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Writes the enchantments on the held mystic into the item name above the hotbar";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        showWeak = general.addBoolean("Show Weak Enchantments", true,
                "Whether enchantments that rarely decide a fight are listed too");
        showLevels = general.addBoolean("Show Levels", true, "Whether each enchantment is followed by its level");
        offset = general.addInt("Offset", 26, 0, 100, " px", "How far above its vanilla spot the item name sits");
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, HighlightTipEvent.class, this::onHighlight);
        EventBus.CLIENT.register(this, RenderHighlightTipEvent.class, event -> event.setY(event.getY() - offset.get()));
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
    }

    public void onHighlight(HighlightTipEvent event) {
        PitMysticItem item = PitMysticItem.fromItemStack(event.getItem());
        if (item == null) return;
        String overview = item.getMysticOverview(showWeak.get(), showLevels.get());
        if (overview.isEmpty()) return;
        if (item.getTier() == 3) {
            event.setTip(overview);
        } else {
            event.setTip(overview + EnumChatFormatting.GRAY + " (" + EnumChatFormatting.WHITE
                    + event.getTip() + EnumChatFormatting.GRAY + ")");
        }
    }
}
