package opentera.event.gui;

import net.minecraft.client.network.NetworkPlayerInfo;

public class TabEntryEvent {
    private final NetworkPlayerInfo info;
    private boolean cancelled;

    public TabEntryEvent(NetworkPlayerInfo info) {
        this.info = info;
    }

    public NetworkPlayerInfo getInfo() {
        return info;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public boolean canEqual(Object other) {
        return other instanceof TabEntryEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof TabEntryEvent)) return false;
        TabEntryEvent that = (TabEntryEvent) other;
        if (!that.canEqual(this) || isCancelled() != that.isCancelled()) return false;
        NetworkPlayerInfo info = getInfo();
        NetworkPlayerInfo otherInfo = that.getInfo();
        return info == null ? otherInfo == null : info.equals(otherInfo);
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + (isCancelled() ? 79 : 97);
        NetworkPlayerInfo info = getInfo();
        result = result * 59 + (info == null ? 43 : info.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "TabEntryEvent(info=" + getInfo() + ", cancelled=" + isCancelled() + ")";
    }
}
