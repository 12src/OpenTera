package opentera.module.visuals;

import java.util.Objects;

public class PitEvent {
    private final String name;
    private final long timestamp;

    public PitEvent(String name, long timestamp) {
        this.name = name;
        this.timestamp = timestamp;
    }

    public String getName() {
        return name;
    }

    public long getTimestamp() {
        return timestamp;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof PitEvent)) return false;
        PitEvent that = (PitEvent) other;
        return that.canEqual(this)
                && getTimestamp() == that.getTimestamp()
                && Objects.equals(getName(), that.getName());
    }

    public boolean canEqual(Object other) {
        return other instanceof PitEvent;
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + Long.hashCode(getTimestamp());
        result = result * 59 + (getName() == null ? 43 : getName().hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "EventListHud.PitEvent(name=" + getName()
                + ", timestamp=" + getTimestamp() + ")";
    }
}
