package opentera.config;

public enum Anchor {
    TOP_LEFT("Top Left", 0, 0),
    TOP_CENTER("Top Center", 0.5f, 0),
    TOP_RIGHT("Top Right", 1, 0),
    LEFT_CENTER("Left Center", 0, 0.5f),
    CENTER("Center", 0.5f, 0.5f),
    RIGHT_CENTER("Right Center", 1, 0.5f),
    BOTTOM_LEFT("Bottom Left", 0, 1),
    BOTTOM_CENTER("Bottom Center", 0.5f, 1),
    BOTTOM_RIGHT("Bottom Right", 1, 1);

    private final String name;
    private final float x;
    private final float y;

    Anchor(String name, float x, float y) {
        this.name = name;
        this.x = x;
        this.y = y;
    }

    public static Anchor at(int column, int row) {
        int x = Math.max(0, Math.min(2, column));
        int y = Math.max(0, Math.min(2, row));
        return values()[y * 3 + x];
    }

    public String getName() {
        return name;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }
}
