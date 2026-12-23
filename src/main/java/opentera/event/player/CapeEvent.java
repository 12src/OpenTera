package opentera.event.player;

import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.util.ResourceLocation;

public class CapeEvent {
    private final NetworkPlayerInfo info;
    private ResourceLocation cape;

    public CapeEvent(NetworkPlayerInfo info, ResourceLocation cape) {
        this.info = info;
        this.cape = cape;
    }

    public NetworkPlayerInfo getInfo() {
        return info;
    }

    public ResourceLocation getCape() {
        return cape;
    }

    public void setCape(ResourceLocation cape) {
        this.cape = cape;
    }

    public boolean canEqual(Object other) {
        return other instanceof CapeEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof CapeEvent)) return false;
        CapeEvent that = (CapeEvent) other;
        if (!that.canEqual(this)) return false;
        NetworkPlayerInfo info = getInfo();
        NetworkPlayerInfo otherInfo = that.getInfo();
        if (info == null ? otherInfo != null : !info.equals(otherInfo)) return false;
        ResourceLocation cape = getCape();
        ResourceLocation otherCape = that.getCape();
        return cape == null ? otherCape == null : cape.equals(otherCape);
    }

    @Override
    public int hashCode() {
        int result = 1;
        NetworkPlayerInfo info = getInfo();
        result = result * 59 + (info == null ? 43 : info.hashCode());
        ResourceLocation cape = getCape();
        result = result * 59 + (cape == null ? 43 : cape.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "CapeEvent(info=" + getInfo() + ", cape=" + getCape() + ")";
    }
}
