package opentera.event.render;

public class RenderGlintEvent {
    private boolean cancelled;

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public boolean canEqual(Object other) {
        return other instanceof RenderGlintEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof RenderGlintEvent)) return false;
        RenderGlintEvent that = (RenderGlintEvent) other;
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
        return "RenderGlintEvent(cancelled=" + isCancelled() + ")";
    }
}
