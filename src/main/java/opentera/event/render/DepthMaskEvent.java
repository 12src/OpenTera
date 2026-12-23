package opentera.event.render;

public class DepthMaskEvent {
    private final boolean flag;
    private boolean cancelled;

    public DepthMaskEvent(boolean flag) {
        this.flag = flag;
    }

    public boolean isFlag() {
        return flag;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public boolean canEqual(Object other) {
        return other instanceof DepthMaskEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof DepthMaskEvent)) return false;
        DepthMaskEvent that = (DepthMaskEvent) other;
        return that.canEqual(this)
                && isFlag() == that.isFlag()
                && isCancelled() == that.isCancelled();
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + (isFlag() ? 79 : 97);
        result = result * 59 + (isCancelled() ? 79 : 97);
        return result;
    }

    @Override
    public String toString() {
        return "DepthMaskEvent(flag=" + isFlag() + ", cancelled=" + isCancelled() + ")";
    }
}
