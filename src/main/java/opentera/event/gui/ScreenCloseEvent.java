package opentera.event.gui;

public class ScreenCloseEvent {
    private boolean cancelled;

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public boolean canEqual(Object other) {
        return other instanceof ScreenCloseEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof ScreenCloseEvent)) return false;
        ScreenCloseEvent that = (ScreenCloseEvent) other;
        return that.canEqual(this)
                && isCancelled() == that.isCancelled();
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + (isCancelled() ? 79 : 97);
        return result;
    }

    @Override
    public String toString() {
        return "ScreenCloseEvent(cancelled=" + isCancelled() + ")";
    }
}
