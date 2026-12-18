package opentera.event;

import java.util.Objects;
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
        return that.canEqual(this)
                && isCancelled() == that.isCancelled()
                && Objects.equals(getInfo(), that.getInfo());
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
