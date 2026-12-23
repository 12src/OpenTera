package opentera.event.render;

public class HurtCameraEffectEvent {
    private float strength = 1.0f;

    public float getStrength() {
        return strength;
    }

    public void setStrength(float strength) {
        this.strength = strength;
    }

    public boolean canEqual(Object other) {
        return other instanceof HurtCameraEffectEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof HurtCameraEffectEvent)) return false;
        HurtCameraEffectEvent that = (HurtCameraEffectEvent) other;
        return that.canEqual(this)
                && Float.compare(getStrength(), that.getStrength()) == 0;
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + Float.hashCode(getStrength());
        return result;
    }

    @Override
    public String toString() {
        return "HurtCameraEffectEvent(strength=" + getStrength() + ")";
    }
}
