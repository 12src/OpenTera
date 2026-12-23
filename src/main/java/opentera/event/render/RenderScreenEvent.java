package opentera.event.render;

import net.minecraft.client.gui.GuiScreen;

public class RenderScreenEvent {
    private final GuiScreen screen;
    private boolean cancelled;

    public RenderScreenEvent(GuiScreen screen) {
        this.screen = screen;
    }

    public GuiScreen getScreen() {
        return screen;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public boolean canEqual(Object other) {
        return other instanceof RenderScreenEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof RenderScreenEvent)) return false;
        RenderScreenEvent that = (RenderScreenEvent) other;
        if (!that.canEqual(this) || isCancelled() != that.isCancelled()) return false;
        GuiScreen screen = getScreen();
        GuiScreen otherScreen = that.getScreen();
        return screen == null ? otherScreen == null : screen.equals(otherScreen);
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + (isCancelled() ? 79 : 97);
        GuiScreen screen = getScreen();
        result = result * 59 + (screen == null ? 43 : screen.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "RenderScreenEvent(screen=" + getScreen() + ", cancelled=" + isCancelled() + ")";
    }
}
