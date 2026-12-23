package opentera.game.pit;

public enum PitEventType {
    BEAST("BEAST"),
    BLOCKHEAD("BLOCKHEAD"),
    PIZZA("PIZZA"),
    RAFFLE("RAFFLE"),
    RAGE_PIT("RAGE PIT"),
    ROBBERY("ROBBERY"),
    SPIRE("SPIRE"),
    SQUADS("SQUADS"),
    TEAM_DEATHMATCH("TDM");

    private final String label;

    PitEventType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static PitEventType fromLabel(String label) {
        for (PitEventType type : values()) {
            if (type.label.equals(label)) return type;
        }
        return null;
    }
}
