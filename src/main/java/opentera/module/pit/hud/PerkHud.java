package opentera.module.pit.hud;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import opentera.config.Anchor;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.game.pit.PitUtils;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.ui.ItemWidget;
import opentera.ui.WidgetUtils;

public class PerkHud implements Module {
    private final List<ItemStack> perks = new ArrayList<>(Collections.nCopies(5, null));
    private boolean captured;
    private ItemWidget widget;

    @Override
    public String getName() {
        return "PerkHUD";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Shows the perks you had on the last time you opened the perk menu";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup group = config.getOrCreateGroup("General");
        BooleanOption vanilla = group.addBoolean("Vanilla Font", true,
                "Whether to draw the perk HUD at the size of Minecraft's own font");
        widget = new ItemWidget("Perk", vanilla, () -> perks, false);
        WidgetUtils.register(config, group, widget, Anchor.LEFT_CENTER, 18, 0);
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, this::onTick);
        WidgetUtils.show(widget);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
        WidgetUtils.hide(widget);
    }

    public void onTick(ClientTickStartEvent event) {
        IInventory menu = perkMenu();
        if (menu == null) {
            captured = false;
            return;
        }
        if (captured) return;
        List<ItemStack> slots = new ArrayList<>();
        boolean populated = false;
        for (int i = 11; i <= 15; i++) {
            ItemStack stack = menu.getStackInSlot(i);
            slots.add(stack);
            populated |= stack != null;
        }
        if (!populated) return;
        perks.clear();
        perks.addAll(slots);
        captured = true;
    }

    private static IInventory perkMenu() {
        EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
        if (player == null || !(player.openContainer instanceof ContainerChest)) return null;
        IInventory menu = ((ContainerChest) player.openContainer).getLowerChestInventory();
        return PitUtils.PERMANENT_UPGRADES.equals(menu.getDisplayName().getUnformattedText())
                && menu.getSizeInventory() > 15 ? menu : null;
    }
}
