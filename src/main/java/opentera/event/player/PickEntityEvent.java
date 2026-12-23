package opentera.event.player;

import java.util.List;
import net.minecraft.entity.Entity;

public class PickEntityEvent {
    private List<Entity> entities;

    public PickEntityEvent(List<Entity> entities) {
        this.entities = entities;
    }

    public List<Entity> getEntities() {
        return entities;
    }

    public void setEntities(List<Entity> entities) {
        this.entities = entities;
    }

    public boolean canEqual(Object other) {
        return other instanceof PickEntityEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof PickEntityEvent)) return false;
        PickEntityEvent that = (PickEntityEvent) other;
        if (!that.canEqual(this)) return false;
        List<Entity> entities = getEntities();
        List<Entity> otherEntities = that.getEntities();
        return entities == null ? otherEntities == null : entities.equals(otherEntities);
    }

    @Override
    public int hashCode() {
        int result = 1;
        List<Entity> entities = getEntities();
        result = result * 59 + (entities == null ? 43 : entities.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "PickEntityEvent(entities=" + getEntities() + ")";
    }
}
