package opentera.event;

import java.util.Objects;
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
        return that.canEqual(this)
                && Objects.equals(getStack(), that.getStack());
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
