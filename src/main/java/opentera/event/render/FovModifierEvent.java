package opentera.event.render;

public class FovModifierEvent {
    private float modifier;

    public FovModifierEvent(float modifier) {
        this.modifier = modifier;
    }

    public float getModifier() {
        return modifier;
    }

    public void setModifier(float modifier) {
        this.modifier = modifier;
    }

    public boolean canEqual(Object other) {
        return other instanceof FovModifierEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof FovModifierEvent)) return false;
        FovModifierEvent that = (FovModifierEvent) other;
        return that.canEqual(this)
                && Float.compare(getModifier(), that.getModifier()) == 0;
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + Float.hashCode(getModifier());
        return result;
    }

    @Override
    public String toString() {
        return "FovModifierEvent(modifier=" + getModifier() + ")";
    }
}
