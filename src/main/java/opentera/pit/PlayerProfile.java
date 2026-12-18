package opentera.pit;

import java.util.Objects;
import java.util.UUID;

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
        result = result * 59 + (getUuid() == null ? 43 : getUuid().hashCode());
        result = result * 59 + (getName() == null ? 43 : getName().hashCode());
        result = result * 59 + (getTabName() == null ? 43 : getTabName().hashCode());
        result = result * 59 + (getReason() == null ? 43 : getReason().hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "PlayerProfile(uuid=" + getUuid()
                + ", name=" + getName()
                + ", tabName=" + getTabName()
                + ", reason=" + getReason() + ")";
    }
}
