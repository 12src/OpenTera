package opentera.ui;

final class ThreatListRow {
    private final String[] columns;
    private final int distanceColor;

    public ThreatListRow(String[] columns, int distanceColor) {
        this.columns = columns;
        this.distanceColor = distanceColor;
    }

    String[] columns() {
        return columns;
    }

    int distanceColor() {
        return distanceColor;
    }
}
