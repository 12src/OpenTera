package opentera.event.gui;

import java.util.List;
import net.minecraft.client.network.NetworkPlayerInfo;

public class TabListEvent {
    private List<NetworkPlayerInfo> entries;

    public TabListEvent(List<NetworkPlayerInfo> entries) {
        this.entries = entries;
    }

    public List<NetworkPlayerInfo> getEntries() {
        return entries;
    }

    public void setEntries(List<NetworkPlayerInfo> entries) {
        this.entries = entries;
    }

    public boolean canEqual(Object other) {
        return other instanceof TabListEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof TabListEvent)) return false;
        TabListEvent that = (TabListEvent) other;
        if (!that.canEqual(this)) return false;
        List<NetworkPlayerInfo> entries = getEntries();
        List<NetworkPlayerInfo> otherEntries = that.getEntries();
        return entries == null ? otherEntries == null : entries.equals(otherEntries);
    }

    @Override
    public int hashCode() {
        int result = 1;
        List<NetworkPlayerInfo> entries = getEntries();
        result = result * 59 + (entries == null ? 43 : entries.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "TabListEvent(entries=" + getEntries() + ")";
    }
}
