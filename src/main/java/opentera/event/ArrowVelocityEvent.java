package opentera.event;

import java.util.Objects;
import net.minecraft.entity.projectile.EntityArrow;

public class ArrowVelocityEvent {
    private final EntityArrow arrow;

    public ArrowVelocityEvent(EntityArrow arrow) {
        this.arrow = arrow;
    }

    public EntityArrow getArrow() {
        return arrow;
    }

    public boolean canEqual(Object other) {
        return other instanceof ArrowVelocityEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof ArrowVelocityEvent)) return false;
        ArrowVelocityEvent that = (ArrowVelocityEvent) other;
        return that.canEqual(this)
                && Objects.equals(getArrow(), that.getArrow());
    }

    @Override
    public int hashCode() {
        int result = 1;
        EntityArrow arrow = getArrow();
        result = result * 59 + (arrow == null ? 43 : arrow.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "ArrowVelocityEvent(arrow=" + getArrow() + ")";
    }
}
