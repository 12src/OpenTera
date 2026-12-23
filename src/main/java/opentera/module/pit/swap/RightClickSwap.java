package opentera.module.pit.swap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.entity.EntityLiving;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.gui.SlotClickEvent;
import opentera.event.input.MouseAction;
import opentera.event.input.MouseActionEvent;
import opentera.game.input.InputUtils;
import opentera.game.pit.PitEnchantmentType;
import opentera.game.pit.PitMysticItem;
import opentera.mixin.AccessorMinecraft;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.module.player.PacketAction;
import opentera.module.player.PacketOrder;

public final class RightClickSwap implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ItemSwap swaps;
    private final DarkSwap dark;
    private final MacroSwap macros;
    private final PacketOrder order;
    private BooleanOption inWorld;
    private BooleanOption inInventory;
    private BooleanOption close;

    public RightClickSwap(ItemSwap swaps, DarkSwap dark, MacroSwap macros, PacketOrder order) {
        this.swaps = swaps;
        this.dark = dark;
        this.macros = macros;
        this.order = order;
    }

    @Override
    public String getName() {
        return "RightClickSwap";
    }

    @Override
    public Category getCategory() {
        return Category.PIT_SWAP;
    }

    @Override
    public String getDescription() {
        return "Wears a piece of armour when you right click it, in your hand or in your inventory";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup group = config.getOrCreateGroup("General");
        inWorld = group.addBoolean("In World", true, "Whether right clicking armour you are holding swaps it onto you");
        inInventory = group.addBoolean("In Inventory", true, "Whether right clicking armour in your own inventory swaps it onto you");
        close = group.addBoolean("Close Inventory", false, "Whether the inventory closes after a swap made inside it");
        ModuleToggle.register(config, true, 0, this::enable, () -> EventBus.CLIENT.unregister(this));
    }

    private void enable() {
        EventBus.CLIENT.register(this, MouseActionEvent.class, this::onUse);
        EventBus.CLIENT.register(this, SlotClickEvent.class, this::onClick);
    }

    private boolean equip(int position, ItemStack stack) {
        if (SwapItems.inPlace(-position, SwapItems.identity(stack))) return false;
        dark.relinquish(-position);
        swaps.equip(-position, SwapItems.identity(stack));
        return true;
    }

    private void onUse(MouseActionEvent event) {
        if (event.isCancelled() || !inWorld.get() || event.getAction() != MouseAction.USE) return;
        ItemStack stack = mc.thePlayer.getHeldItem();
        if (stack == null || !(stack.getItem() instanceof ItemArmor)) return;
        PitMysticItem mystic = PitMysticItem.fromItemStack(stack);
        if (mystic != null && mystic.hasEnchantment(PitEnchantmentType.P_TRASH_PANDA)) return;
        MovingObjectPosition hit = mc.objectMouseOver;
        if (mc.theWorld != null && hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
                && hit.getBlockPos() != null && mc.theWorld.getBlockState(hit.getBlockPos()).getBlock() == Blocks.ender_chest) return;
        int position = EntityLiving.getArmorPosition(stack);
        if (position == 0 || mc.thePlayer.inventory.armorInventory[position - 1] == null) return;
        if (!equip(position, stack)) return;
        ((AccessorMinecraft) mc).setRightClickDelayTimer(4);
        event.setCancelled(true);
    }

    private void onClick(SlotClickEvent event) {
        if (event.isCancelled() || !inInventory.get() || event.getMode() != 0 || event.getButton() != 1
                || event.getSlotId() < 9 || !(mc.currentScreen instanceof GuiInventory)
                || mc.thePlayer.inventory.getItemStack() != null) return;
        Slot slot = event.getSlot();
        if (slot == null || !slot.getHasStack()) return;
        ItemStack stack = slot.getStack();
        int position = SwapItems.armorSlot(stack);
        if (position == 0 ? !macros.rightClick(stack) : !equip(position, stack)) return;
        event.setCancelled(true);
        if (close.get() && order.allows(PacketAction.CLOSE_INVENTORY)) {
            mc.thePlayer.closeScreen();
            InputUtils.updateMovementKeys();
        }
    }
}
