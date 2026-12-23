package opentera.event.player;

import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.util.ResourceLocation;

public class SkinEvent {
    private final NetworkPlayerInfo info;
    private ResourceLocation skin;

    public SkinEvent(NetworkPlayerInfo info, ResourceLocation skin) {
        this.info = info;
        this.skin = skin;
    }

    public NetworkPlayerInfo getInfo() {
        return info;
    }

    public ResourceLocation getSkin() {
        return skin;
    }

    public void setSkin(ResourceLocation skin) {
        this.skin = skin;
    }

    public boolean canEqual(Object other) {
        return other instanceof SkinEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof SkinEvent)) return false;
        SkinEvent that = (SkinEvent) other;
        if (!that.canEqual(this)) return false;
        NetworkPlayerInfo info = getInfo();
        NetworkPlayerInfo otherInfo = that.getInfo();
        if (info == null ? otherInfo != null : !info.equals(otherInfo)) return false;
        ResourceLocation skin = getSkin();
        ResourceLocation otherSkin = that.getSkin();
        return skin == null ? otherSkin == null : skin.equals(otherSkin);
    }

    @Override
    public int hashCode() {
        int result = 1;
        NetworkPlayerInfo info = getInfo();
        result = result * 59 + (info == null ? 43 : info.hashCode());
        ResourceLocation skin = getSkin();
        result = result * 59 + (skin == null ? 43 : skin.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "SkinEvent(info=" + getInfo() + ", skin=" + getSkin() + ")";
    }
}
