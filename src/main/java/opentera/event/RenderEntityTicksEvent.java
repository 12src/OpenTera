package opentera.event;

import java.util.Objects;
import net.minecraft.entity.Entity;

public class RenderEntityTicksEvent {
    private final Entity entity;
    private float partialTicks;

    public RenderEntityTicksEvent(Entity entity) {
        this.entity = entity;
    }

    public Entity getEntity() {
        return entity;
    }

    public float getPartialTicks() {
        return partialTicks;
    }

    public void setPartialTicks(float partialTicks) {
        this.partialTicks = partialTicks;
    }

    protected boolean canEqual(Object other) {
        return other instanceof RenderEntityTicksEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof RenderEntityTicksEvent)) return false;
        RenderEntityTicksEvent that = (RenderEntityTicksEvent) other;
        return that.canEqual(this)
                && Float.compare(getPartialTicks(), that.getPartialTicks()) == 0
                && Objects.equals(getEntity(), that.getEntity());
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + Float.hashCode(getPartialTicks());
        Entity entity = getEntity();
        result = result * 59 + (entity == null ? 43 : entity.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "RenderEntityTicksEvent(entity=" + getEntity() + ", partialTicks=" + getPartialTicks() + ")";
    }
}
