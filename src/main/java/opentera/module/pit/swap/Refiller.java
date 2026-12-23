package opentera.module.pit.swap;

import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import opentera.config.BooleanOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.input.MouseAction;
import opentera.event.input.MouseActionEvent;
import opentera.game.pit.PitUtils;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.module.player.PacketAction;
import opentera.module.player.PacketOrder;
import opentera.module.player.Scaffold;

public final class Refiller implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ItemSwap items;
    private final PacketOrder order;
    private final Scaffold scaffold;
    private IntOption delay;
    private BooleanOption dropBottle;
    private Predicate<ItemStack> refill;
    private int slot;
    private int remaining;

    public Refiller(ItemSwap items, PacketOrder order, Scaffold scaffold) {
        this.items = items;
        this.order = order;
        this.scaffold = scaffold;
    }

    @Override
    public String getName() {
        return "Refiller";
    }

    @Override
    public Category getCategory() {
        return Category.PIT_SWAP;
    }

    @Override
    public String getDescription() {
        return "Refills a hotbar slot you empty by placing your last block or drinking your last Potion Of Jump IV";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        delay = general.addInt("Delay", 5, 0, 20, " t",
                "How long to wait after the slot runs out before bringing more");
        dropBottle = general.addBoolean("Drop Bottle", true,
                "Whether to throw away the empty bottle a Potion Of Jump IV leaves behind before bringing more");
        ModuleToggle.register(config, true, 0, this::enable, this::disable);
    }

    private void enable() {
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, this::tick);
        EventBus.CLIENT.register(this, MouseActionEvent.class, this::watch);
    }

    private void disable() {
        EventBus.CLIENT.unregister(this);
        refill = null;
    }

    private void watch(MouseActionEvent event) {
        if (event.isCancelled() || event.getAction() != MouseAction.USE) return;
        ItemStack stack = mc.thePlayer.getHeldItem();
        if (stack == null || !(stack.getItem() instanceof ItemBlock) && !PitUtils.isJumpPotion(stack)) return;
        if (isExhaustedBlock(mc.thePlayer.inventory.currentItem)) {
            event.setCancelled(true);
            if (refill != null) return;
        }
        String name = stack.getDisplayName();
        refill = item -> item != null && item.getDisplayName().equals(name);
        slot = mc.thePlayer.inventory.currentItem;
        remaining = delay.get();
    }

    private boolean isExhaustedBlock(int index) {
        ItemStack stack = mc.thePlayer.inventory.mainInventory[index];
        return stack != null && stack.getItem() instanceof ItemBlock && items.blockCount(index) == 0;
    }

    private void tick(ClientTickStartEvent event) {
        if (refill == null) return;
        if (mc.thePlayer == null || mc.theWorld == null || scaffold.isBuilding()
                || mc.currentScreen != null && !items.ownsInventory()) {
            refill = null;
            return;
        }
        InventoryPlayer inventory = mc.thePlayer.inventory;
        ItemStack stack = inventory.mainInventory[slot];
        boolean exhausted = isExhaustedBlock(slot);
        if (refill.test(stack) && !exhausted) {
            remaining = delay.get();
            return;
        }
        if (stack != null && !exhausted && stack.getItem() != Items.glass_bottle) {
            refill = null;
            return;
        }
        if (dropBottle.get() && stack != null && stack.getItem() == Items.glass_bottle && inventory.currentItem == slot) {
            if (mc.currentScreen != null || !order.allows(PacketAction.DROP)) return;
            mc.thePlayer.dropOneItem(true);
            inventory.decrStackSize(slot, stack.stackSize);
        }
        if (remaining-- > 0) return;
        items.equip(slot, refill);
        refill = null;
    }
}
