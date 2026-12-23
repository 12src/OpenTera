package opentera.module.pit;

import net.minecraft.util.EnumChatFormatting;
import opentera.config.ModuleConfig;
import opentera.event.EventBus;
import opentera.event.gui.TooltipEvent;
import opentera.game.HypixelUtils;
import opentera.game.pit.PitItemType;
import opentera.game.pit.PitMysticItem;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public class PantsColor implements Module {
    private static final String[] COLORS = {"Red", "Yellow", "Blue", "Orange", "Green"};
    private static final EnumChatFormatting[] FORMATTING = {
            EnumChatFormatting.RED, EnumChatFormatting.YELLOW, EnumChatFormatting.BLUE,
            EnumChatFormatting.GOLD, EnumChatFormatting.GREEN
    };

    @Override
    public String getName() {
        return "PantsColor";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Adds which pants colour a mystic sword or bow needs for Tier 3 to its tooltip";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, TooltipEvent.class, this::onTooltip);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
    }

    public void onTooltip(TooltipEvent event) {
        if (!HypixelUtils.isInPit()) return;
        PitMysticItem item = PitMysticItem.fromItemStack(event.getItem());
        if (item == null) return;
        if (item.getType() != PitItemType.SWORD && item.getType() != PitItemType.BOW) return;
        if (item.getTier() == 3) return;
        String color = COLORS[item.getNonce() % COLORS.length];
        EnumChatFormatting formatting = FORMATTING[item.getNonce() % FORMATTING.length];
        event.getLines().add("");
        event.getLines().add(formatting + "Requires " + color + " pants for Tier 3");
    }
}
