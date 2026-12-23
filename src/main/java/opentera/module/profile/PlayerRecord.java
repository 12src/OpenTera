package opentera.module.profile;

import java.util.UUID;

public class PlayerRecord {
    private final UUID uuid;
    private String name;
    private int kills;
    private int deaths;

    public PlayerRecord(UUID uuid, String name, int kills, int deaths) {
        this.uuid = uuid;
        this.name = name;
        this.kills = kills;
        this.deaths = deaths;
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }

    public int getKills() {
        return kills;
    }

    public int getDeaths() {
        return deaths;
    }

    void record(String currentName, boolean kill) {
        name = currentName;
        if (kill) kills++;
        else deaths++;
    }
}
