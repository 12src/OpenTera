package opentera.event.render;

import net.minecraft.item.ItemStack;

public class EquippedItemUpdateEvent {
    private ItemStack stack;

    public EquippedItemUpdateEvent(ItemStack stack) {
        this.stack = stack;
    }

    public ItemStack getStack() {
        return stack;
    }

    public void setStack(ItemStack stack) {
        this.stack = stack;
    }

    public boolean canEqual(Object other) {
        return other instanceof EquippedItemUpdateEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof EquippedItemUpdateEvent)) return false;
        EquippedItemUpdateEvent that = (EquippedItemUpdateEvent) other;
        if (!that.canEqual(this)) return false;
        ItemStack stack = getStack();
        ItemStack otherStack = that.getStack();
        return stack == null ? otherStack == null : stack.equals(otherStack);
    }

    @Override
    public int hashCode() {
        int result = 1;
        ItemStack stack = getStack();
        result = result * 59 + (stack == null ? 43 : stack.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "EquippedItemUpdateEvent(stack=" + getStack() + ")";
    }
}
