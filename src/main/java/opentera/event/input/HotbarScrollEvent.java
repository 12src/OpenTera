package opentera.event.input;

public class HotbarScrollEvent {
    private final int direction;
    private boolean cancelled;

    public HotbarScrollEvent(int direction) {
        this.direction = direction;
    }

    public int getDirection() {
        return direction;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public boolean canEqual(Object other) {
        return other instanceof HotbarScrollEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof HotbarScrollEvent)) return false;
        HotbarScrollEvent that = (HotbarScrollEvent) other;
        return that.canEqual(this)
                && getDirection() == that.getDirection()
                && isCancelled() == that.isCancelled();
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + getDirection();
        result = result * 59 + (isCancelled() ? 79 : 97);
        return result;
    }

    @Override
    public String toString() {
        return "HotbarScrollEvent(direction=" + getDirection() + ", cancelled=" + isCancelled() + ")";
    }
}
