package opentera.event.render;

public class RenderHighlightTipEvent {
    private float y;

    public RenderHighlightTipEvent(float y) {
        this.y = y;
    }

    public float getY() {
        return y;
    }

    public void setY(float y) {
        this.y = y;
    }

    public boolean canEqual(Object other) {
        return other instanceof RenderHighlightTipEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof RenderHighlightTipEvent)) return false;
        RenderHighlightTipEvent that = (RenderHighlightTipEvent) other;
        return that.canEqual(this)
                && Float.compare(getY(), that.getY()) == 0;
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + Float.hashCode(getY());
        return result;
    }

    @Override
    public String toString() {
        return "RenderHighlightTipEvent(y=" + getY() + ")";
    }
}
