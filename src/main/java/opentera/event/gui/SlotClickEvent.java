package opentera.event.gui;

import net.minecraft.inventory.Slot;

public class SlotClickEvent {
    private final Slot slot;
    private final int slotId;
    private final int button;
    private final int mode;
    private boolean cancelled;

    public SlotClickEvent(Slot slot, int slotId, int button, int mode) {
        this.slot = slot;
        this.slotId = slotId;
        this.button = button;
        this.mode = mode;
    }

    public Slot getSlot() {
        return slot;
    }

    public int getSlotId() {
        return slotId;
    }

    public int getButton() {
        return button;
    }

    public int getMode() {
        return mode;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public boolean canEqual(Object other) {
        return other instanceof SlotClickEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof SlotClickEvent)) return false;
        SlotClickEvent that = (SlotClickEvent) other;
        if (!that.canEqual(this) || getSlotId() != that.getSlotId() || getButton() != that.getButton()
                || getMode() != that.getMode() || isCancelled() != that.isCancelled()) return false;
        Slot slot = getSlot();
        Slot otherSlot = that.getSlot();
        return slot == null ? otherSlot == null : slot.equals(otherSlot);
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + getSlotId();
        result = result * 59 + getButton();
        result = result * 59 + getMode();
        result = result * 59 + (isCancelled() ? 79 : 97);
        Slot slot = getSlot();
        result = result * 59 + (slot == null ? 43 : slot.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "SlotClickEvent(slot=" + getSlot()
                + ", slotId=" + getSlotId()
                + ", button=" + getButton()
                + ", mode=" + getMode()
                + ", cancelled=" + isCancelled() + ")";
    }
}
