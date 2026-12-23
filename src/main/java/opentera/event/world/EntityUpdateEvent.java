package opentera.event.world;

import net.minecraft.entity.Entity;

public class EntityUpdateEvent {
    private final Entity entity;
    private boolean cancelled;

    public EntityUpdateEvent(Entity entity) {
        this.entity = entity;
    }

    public Entity getEntity() {
        return entity;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    protected boolean canEqual(Object other) {
        return other instanceof EntityUpdateEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof EntityUpdateEvent)) return false;
        EntityUpdateEvent that = (EntityUpdateEvent) other;
        if (!that.canEqual(this) || isCancelled() != that.isCancelled()) return false;
        Entity entity = getEntity();
        Entity otherEntity = that.getEntity();
        return entity == null ? otherEntity == null : entity.equals(otherEntity);
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + (isCancelled() ? 79 : 97);
        Entity entity = getEntity();
        result = result * 59 + (entity == null ? 43 : entity.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "EntityUpdateEvent(entity=" + getEntity() + ", cancelled=" + isCancelled() + ")";
    }
}
