package opentera.event.player;

public class ItemUseStopEvent {
    private boolean cancelled;

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public boolean canEqual(Object other) {
        return other instanceof ItemUseStopEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof ItemUseStopEvent)) return false;
        ItemUseStopEvent that = (ItemUseStopEvent) other;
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
        return "ItemUseStopEvent(cancelled=" + isCancelled() + ")";
    }
}
