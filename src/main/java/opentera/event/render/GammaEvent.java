package opentera.event.render;

public class GammaEvent {
    private float gamma;

    public GammaEvent(float gamma) {
        this.gamma = gamma;
    }

    public float getGamma() {
        return gamma;
    }

    public void setGamma(float gamma) {
        this.gamma = gamma;
    }

    public boolean canEqual(Object other) {
        return other instanceof GammaEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof GammaEvent)) return false;
        GammaEvent that = (GammaEvent) other;
        return that.canEqual(this)
                && Float.compare(getGamma(), that.getGamma()) == 0;
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + Float.hashCode(getGamma());
        return result;
    }

    @Override
    public String toString() {
        return "GammaEvent(gamma=" + getGamma() + ")";
    }
}
