package opentera.event.render;

public class CameraDetachEvent {
    private boolean detached;

    public boolean isDetached() {
        return detached;
    }

    public void setDetached(boolean detached) {
        this.detached = detached;
    }

    public boolean canEqual(Object other) {
        return other instanceof CameraDetachEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof CameraDetachEvent)) return false;
        CameraDetachEvent that = (CameraDetachEvent) other;
        return that.canEqual(this)
                && isDetached() == that.isDetached();
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + (isDetached() ? 79 : 97);
        return result;
    }

    @Override
    public String toString() {
        return "CameraDetachEvent(detached=" + isDetached() + ")";
    }
}
