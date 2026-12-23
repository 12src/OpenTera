package opentera.event.render;

public class RenderWorldEvent {
    private final float partialTicks;

    public RenderWorldEvent(float partialTicks) {
        this.partialTicks = partialTicks;
    }

    public float getPartialTicks() {
        return partialTicks;
    }

    public boolean canEqual(Object other) {
        return other instanceof RenderWorldEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof RenderWorldEvent)) return false;
        RenderWorldEvent that = (RenderWorldEvent) other;
        return that.canEqual(this)
                && Float.compare(getPartialTicks(), that.getPartialTicks()) == 0;
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + Float.hashCode(getPartialTicks());
        return result;
    }

    @Override
    public String toString() {
        return "RenderWorldEvent(partialTicks=" + getPartialTicks() + ")";
    }
}
