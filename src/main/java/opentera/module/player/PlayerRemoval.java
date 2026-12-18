package opentera.module.player;

import java.util.UUID;

public final class PlayerRemoval {
    private final UUID uuid;
    private final String tabName;
    private final long time;

    public PlayerRemoval(UUID uuid, String tabName, long time) {
        this.uuid = uuid;
        this.tabName = tabName;
        this.time = time;
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getTabName() {
        return tabName;
    }

    public long getTime() {
        return time;
    }
}
