package opentera.module.visuals;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.ItemStack;
import opentera.config.Anchor;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.ui.ItemWidget;
import opentera.ui.WidgetUtils;

public class ArmorHud implements Module {
    private BooleanOption hand;
    private BooleanOption helmet;
    private BooleanOption chestplate;
    private BooleanOption leggings;
    private BooleanOption boots;
    private ItemWidget widget;

    @Override
    public String getName() {
        return "ArmorHUD";
    }

    @Override
    public Category getCategory() {
        return Category.VISUALS;
    }

    @Override
    public String getDescription() {
        return "Shows what you are wearing and holding, with the mystic enchantments on each piece";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup group = config.getOrCreateGroup("General");
        hand = group.addBoolean("Show Item In Hand", true,
                "Whether to show the item you are holding, with your arrow count on a bow");
        helmet = group.addBoolean("Show Helmet", true, "Whether to show your helmet");
        chestplate = group.addBoolean("Show Chestplate", true, "Whether to show your chestplate");
        leggings = group.addBoolean("Show Leggings", true, "Whether to show your leggings");
        boots = group.addBoolean("Show Boots", true, "Whether to show your boots");
        BooleanOption vanilla = group.addBoolean("Vanilla Font", true,
                "Whether to draw the armour HUD with Minecraft's own font");
        widget = new ItemWidget("Armor", vanilla, this::equipment, true);
        WidgetUtils.register(config, group, widget, "Perk", Anchor.RIGHT_CENTER, Anchor.LEFT_CENTER, 16, 0, false);
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        WidgetUtils.show(widget);
    }

    public void onDisable() {
        WidgetUtils.hide(widget);
    }

    private List<ItemStack> equipment() {
        List<ItemStack> items = new ArrayList<>();
        if (hand.get()) items.add(slot(0));
        if (helmet.get()) items.add(slot(4));
        if (chestplate.get()) items.add(slot(3));
        if (leggings.get()) items.add(slot(2));
        if (boots.get()) items.add(slot(1));
        return items;
    }

    private static ItemStack slot(int index) {
        EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
        return player == null ? null : player.getEquipmentInSlot(index);
    }
}
