package opentera.event.gui;

import java.util.Objects;
import net.minecraft.item.ItemStack;

public class HighlightTipEvent {
    private final ItemStack item;
    private String tip;

    public HighlightTipEvent(ItemStack item, String tip) {
        this.item = item;
        this.tip = tip;
    }

    public ItemStack getItem() {
        return item;
    }

    public String getTip() {
        return tip;
    }

    public void setTip(String tip) {
        this.tip = tip;
    }

    public boolean canEqual(Object other) {
        return other instanceof HighlightTipEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof HighlightTipEvent)) return false;
        HighlightTipEvent that = (HighlightTipEvent) other;
        return that.canEqual(this)
                && Objects.equals(getItem(), that.getItem())
                && Objects.equals(getTip(), that.getTip());
    }

    @Override
    public int hashCode() {
        int result = 1;
        ItemStack item = getItem();
        result = result * 59 + (item == null ? 43 : item.hashCode());
        String tip = getTip();
        result = result * 59 + (tip == null ? 43 : tip.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "HighlightTipEvent(item=" + getItem() + ", tip=" + getTip() + ")";
    }
}
