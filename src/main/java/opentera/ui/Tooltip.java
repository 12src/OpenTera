package opentera.ui;

public final class Tooltip {
    public final String text;
    public final float x;
    public final float y;
    public final boolean up;

    public Tooltip(String text, float x, float y, boolean up) {
        this.text = text;
        this.x = x;
        this.y = y;
        this.up = up;
    }
}
