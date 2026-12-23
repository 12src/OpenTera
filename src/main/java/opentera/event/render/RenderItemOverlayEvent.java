package opentera.event.render;

import java.util.Objects;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.item.ItemStack;

public class RenderItemOverlayEvent {
    private final FontRenderer font;
    private final ItemStack item;
    private final int x;
    private final int y;

    public RenderItemOverlayEvent(FontRenderer font, ItemStack item, int x, int y) {
        this.font = font;
        this.item = item;
        this.x = x;
        this.y = y;
    }

    public FontRenderer getFont() {
        return font;
    }

    public ItemStack getItem() {
        return item;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public boolean canEqual(Object other) {
        return other instanceof RenderItemOverlayEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof RenderItemOverlayEvent)) return false;
        RenderItemOverlayEvent that = (RenderItemOverlayEvent) other;
        if (!that.canEqual(this) || getX() != that.getX() || getY() != that.getY()) return false;
        FontRenderer font = getFont();
        FontRenderer otherFont = that.getFont();
        if (font == null ? otherFont != null : !font.equals(otherFont)) return false;
        return Objects.equals(getItem(), that.getItem());
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + getX();
        result = result * 59 + getY();
        FontRenderer font = getFont();
        result = result * 59 + (font == null ? 43 : font.hashCode());
        ItemStack item = getItem();
        result = result * 59 + (item == null ? 43 : item.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "RenderItemOverlayEvent(font=" + getFont()
                + ", item=" + getItem()
                + ", x=" + getX()
                + ", y=" + getY() + ")";
    }
}
