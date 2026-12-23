package opentera.event.gui;

import net.minecraft.client.network.NetworkPlayerInfo;

public class TabNameEvent {
    private final NetworkPlayerInfo info;
    private String name;

    public TabNameEvent(NetworkPlayerInfo info, String name) {
        this.info = info;
        this.name = name;
    }

    public NetworkPlayerInfo getInfo() {
        return info;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean canEqual(Object other) {
        return other instanceof TabNameEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof TabNameEvent)) return false;
        TabNameEvent that = (TabNameEvent) other;
        if (!that.canEqual(this)) return false;
        NetworkPlayerInfo info = getInfo();
        NetworkPlayerInfo otherInfo = that.getInfo();
        if (info == null ? otherInfo != null : !info.equals(otherInfo)) return false;
        String name = getName();
        String otherName = that.getName();
        return name == null ? otherName == null : name.equals(otherName);
    }

    @Override
    public int hashCode() {
        int result = 1;
        NetworkPlayerInfo info = getInfo();
        result = result * 59 + (info == null ? 43 : info.hashCode());
        String name = getName();
        result = result * 59 + (name == null ? 43 : name.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "TabNameEvent(info=" + getInfo() + ", name=" + getName() + ")";
    }
}
