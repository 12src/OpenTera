package opentera.event.gui;

import java.util.List;
import java.util.Objects;
import net.minecraft.item.ItemStack;

public class TooltipEvent {
    private final ItemStack item;
    private final List<String> lines;

    public TooltipEvent(ItemStack item, List<String> lines) {
        this.item = item;
        this.lines = lines;
    }

    public ItemStack getItem() {
        return item;
    }

    public List<String> getLines() {
        return lines;
    }

    public boolean canEqual(Object other) {
        return other instanceof TooltipEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof TooltipEvent)) return false;
        TooltipEvent that = (TooltipEvent) other;
        if (!that.canEqual(this) || !Objects.equals(getItem(), that.getItem())) return false;
        List<String> lines = getLines();
        List<String> otherLines = that.getLines();
        return lines == null ? otherLines == null : lines.equals(otherLines);
    }

    @Override
    public int hashCode() {
        int result = 1;
        ItemStack item = getItem();
        result = result * 59 + (item == null ? 43 : item.hashCode());
        List<String> lines = getLines();
        result = result * 59 + (lines == null ? 43 : lines.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "TooltipEvent(item=" + getItem() + ", lines=" + getLines() + ")";
    }
}
