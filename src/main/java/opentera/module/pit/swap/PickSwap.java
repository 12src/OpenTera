package opentera.module.pit.swap;

import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import opentera.config.ModuleConfig;
import opentera.event.EventBus;
import opentera.event.input.MouseAction;
import opentera.event.input.MouseActionEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public final class PickSwap implements Module {
    private final ItemSwap swaps;
    private final DarkSwap dark;
    private static final Predicate<ItemStack> OBSIDIAN = stack ->
            stack != null && stack.getItem() == Item.getItemFromBlock(Blocks.obsidian);
    private static final Predicate<ItemStack> PICKAXE = stack -> stack != null && stack.getItem() == Items.golden_pickaxe;

    public PickSwap(ItemSwap swaps, DarkSwap dark) {
        this.swaps = swaps;
        this.dark = dark;
    }

    @Override
    public String getName() {
        return "PickSwap";
    }

    @Override
    public Category getCategory() {
        return Category.PIT_SWAP;
    }

    @Override
    public String getDescription() {
        return "Swaps the slot you hold between obsidian and a golden pickaxe when you left click";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleToggle.register(config, true, 0,
                () -> EventBus.CLIENT.register(this, MouseActionEvent.class, this::onAttack),
                () -> EventBus.CLIENT.unregister(this));
    }

    private void onAttack(MouseActionEvent event) {
        if (event.isCancelled() || event.getAction() != MouseAction.ATTACK) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return;
        ItemStack held = mc.thePlayer.getHeldItem();
        Predicate<ItemStack> target;
        if (OBSIDIAN.test(held)) target = PICKAXE;
        else if (PICKAXE.test(held)) target = OBSIDIAN;
        else return;
        if (SwapItems.findSlot(target) < 0) return;
        int slot = mc.thePlayer.inventory.currentItem;
        dark.relinquish(slot);
        swaps.equip(slot, target);
        event.setCancelled(true);
    }
}
