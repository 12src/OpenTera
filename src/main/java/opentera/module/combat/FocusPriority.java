package opentera.module.combat;

public enum FocusPriority {
    DISABLED("Disabled"),
    EVENT_ENEMY("Event / Enemy"),
    THREAT("Threat"),
    NON_THREAT("Non-Threat");

    private final String label;

    FocusPriority(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
