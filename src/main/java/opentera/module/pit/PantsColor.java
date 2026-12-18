package opentera.module.pit;

import net.minecraft.util.EnumChatFormatting;
import opentera.config.ModuleConfig;
import opentera.event.TooltipEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.pit.PitItemType;
import opentera.pit.PitMysticItem;
import opentera.util.HypixelUtils;
import opentera.util.ModuleUtils;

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
        ModuleUtils.init(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        ModuleUtils.events().register(this, TooltipEvent.class, this::onTooltip);
    }

    public void onDisable() {
        ModuleUtils.events().unregister(this);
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
