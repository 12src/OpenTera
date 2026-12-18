package opentera.module.visuals;

public class PlayerEspColors {
    private final int box;
    private final int outline;

    public PlayerEspColors(int box, int outline) {
        this.box = box;
        this.outline = outline;
    }

    public int getBox() {
        return box;
    }

    public int getOutline() {
        return outline;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof PlayerEspColors)) return false;
        PlayerEspColors that = (PlayerEspColors) other;
        return that.canEqual(this)
                && getBox() == that.getBox()
                && getOutline() == that.getOutline();
    }

    public boolean canEqual(Object other) {
        return other instanceof PlayerEspColors;
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + getBox();
        result = result * 59 + getOutline();
        return result;
    }

    @Override
    public String toString() {
        return "PlayerEsp.Colors(box=" + getBox()
                + ", outline=" + getOutline() + ")";
    }
}
