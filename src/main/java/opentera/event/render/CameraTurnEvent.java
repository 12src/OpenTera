package opentera.event.render;

public class CameraTurnEvent {
    private final float yaw;
    private final float pitch;
    private boolean cancelled;

    public CameraTurnEvent(float yaw, float pitch) {
        this.yaw = yaw;
        this.pitch = pitch;
    }

    public float getYaw() {
        return yaw;
    }

    public float getPitch() {
        return pitch;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public boolean canEqual(Object other) {
        return other instanceof CameraTurnEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof CameraTurnEvent)) return false;
        CameraTurnEvent that = (CameraTurnEvent) other;
        return that.canEqual(this)
                && Float.compare(getYaw(), that.getYaw()) == 0
                && Float.compare(getPitch(), that.getPitch()) == 0
                && isCancelled() == that.isCancelled();
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + Float.hashCode(getYaw());
        result = result * 59 + Float.hashCode(getPitch());
        result = result * 59 + (isCancelled() ? 79 : 97);
        return result;
    }

    @Override
    public String toString() {
        return "CameraTurnEvent(yaw=" + getYaw() + ", pitch=" + getPitch() + ", cancelled=" + isCancelled() + ")";
    }
}
