package opentera.event.player;

public class HeldSlotSyncEvent {
    private int slot;

    public HeldSlotSyncEvent(int slot) {
        this.slot = slot;
    }

    public int getSlot() {
        return slot;
    }

    public void setSlot(int slot) {
        this.slot = slot;
    }

    public boolean canEqual(Object other) {
        return other instanceof HeldSlotSyncEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof HeldSlotSyncEvent)) return false;
        HeldSlotSyncEvent that = (HeldSlotSyncEvent) other;
        return that.canEqual(this)
                && getSlot() == that.getSlot();
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + getSlot();
        return result;
    }

    @Override
    public String toString() {
        return "HeldSlotSyncEvent(slot=" + getSlot() + ")";
    }
}
