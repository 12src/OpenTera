package opentera.event;

import java.util.Objects;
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
        return that.canEqual(this)
                && Objects.equals(getInfo(), that.getInfo())
                && Objects.equals(getCape(), that.getCape());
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
