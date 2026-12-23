package opentera.event.player;

import net.minecraft.scoreboard.Team;

public class FormatNameEvent {
    private final Team team;
    private final String player;
    private String name;

    public FormatNameEvent(Team team, String player, String name) {
        this.team = team;
        this.player = player;
        this.name = name;
    }

    public Team getTeam() {
        return team;
    }

    public String getPlayer() {
        return player;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean canEqual(Object other) {
        return other instanceof FormatNameEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof FormatNameEvent)) return false;
        FormatNameEvent that = (FormatNameEvent) other;
        if (!that.canEqual(this)) return false;
        Team team = getTeam();
        Team otherTeam = that.getTeam();
        if (team == null ? otherTeam != null : !team.equals(otherTeam)) return false;
        String player = getPlayer();
        String otherPlayer = that.getPlayer();
        if (player == null ? otherPlayer != null : !player.equals(otherPlayer)) return false;
        String name = getName();
        String otherName = that.getName();
        return name == null ? otherName == null : name.equals(otherName);
    }

    @Override
    public int hashCode() {
        int result = 1;
        Team team = getTeam();
        result = result * 59 + (team == null ? 43 : team.hashCode());
        String player = getPlayer();
        result = result * 59 + (player == null ? 43 : player.hashCode());
        String name = getName();
        result = result * 59 + (name == null ? 43 : name.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "FormatNameEvent(team=" + getTeam() + ", player=" + getPlayer() + ", name=" + getName() + ")";
    }
}
