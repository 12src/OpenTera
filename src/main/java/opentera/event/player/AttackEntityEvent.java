package opentera.event.player;

import net.minecraft.entity.Entity;

public class AttackEntityEvent {
    private final Entity target;
    private boolean cancelled;

    public AttackEntityEvent(Entity target) {
        this.target = target;
    }

    public Entity getTarget() {
        return target;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public boolean canEqual(Object other) {
        return other instanceof AttackEntityEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof AttackEntityEvent)) return false;
        AttackEntityEvent that = (AttackEntityEvent) other;
        if (!that.canEqual(this) || isCancelled() != that.isCancelled()) return false;
        Entity target = getTarget();
        Entity otherTarget = that.getTarget();
        return target == null ? otherTarget == null : target.equals(otherTarget);
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + (isCancelled() ? 79 : 97);
        Entity target = getTarget();
        result = result * 59 + (target == null ? 43 : target.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "AttackEntityEvent(target=" + getTarget() + ", cancelled=" + isCancelled() + ")";
    }
}
