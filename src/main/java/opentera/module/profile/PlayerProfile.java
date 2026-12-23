package opentera.module.profile;

import com.mojang.authlib.GameProfile;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.client.network.NetworkPlayerInfo;
import opentera.game.HypixelUtils;

public class PlayerProfile {
    private final UUID uuid;
    private final String name;
    private final String tabName;
    private final String reason;

    public PlayerProfile(UUID uuid, String name, String tabName, String reason) {
        this.uuid = uuid;
        this.name = name;
        this.tabName = tabName;
        this.reason = reason;
    }

    static PlayerProfile lookup(String name) {
        NetworkPlayerInfo info = HypixelUtils.playerInfo(name);
        if (info == null || HypixelUtils.isSyntheticId(info.getGameProfile().getId())) {
            return new PlayerProfile(null, name, name, null);
        }
        GameProfile profile = info.getGameProfile();
        return new PlayerProfile(profile.getId(), profile.getName(), HypixelUtils.tabName(info), null);
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }

    public String getTabName() {
        return tabName;
    }

    public String getReason() {
        return reason;
    }

    public PlayerProfile withReason(String reason) {
        return new PlayerProfile(uuid, name, tabName, reason);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof PlayerProfile)) return false;
        PlayerProfile that = (PlayerProfile) other;
        return that.canEqual(this)
                && Objects.equals(getUuid(), that.getUuid())
                && Objects.equals(getName(), that.getName())
                && Objects.equals(getTabName(), that.getTabName())
                && Objects.equals(getReason(), that.getReason());
    }

    public boolean canEqual(Object other) {
        return other instanceof PlayerProfile;
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + fieldHash(getUuid());
        result = result * 59 + fieldHash(getName());
        result = result * 59 + fieldHash(getTabName());
        result = result * 59 + fieldHash(getReason());
        return result;
    }

    private static int fieldHash(Object value) {
        return value == null ? 43 : value.hashCode();
    }

    @Override
    public String toString() {
        return "PlayerProfile(uuid=" + getUuid()
                + ", name=" + getName()
                + ", tabName=" + getTabName()
                + ", reason=" + getReason() + ")";
    }
}
