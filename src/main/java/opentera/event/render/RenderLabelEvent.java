package opentera.event.render;

import java.util.Objects;
import net.minecraft.entity.Entity;

public class RenderLabelEvent {
    private final Entity entity;
    private final String text;
    private final double x;
    private final double y;
    private final double z;
    private final int maxDistance;
    private boolean cancelled;

    public RenderLabelEvent(Entity entity, String text, double x, double y, double z, int maxDistance) {
        this.entity = entity;
        this.text = text;
        this.x = x;
        this.y = y;
        this.z = z;
        this.maxDistance = maxDistance;
    }

    public Entity getEntity() {
        return entity;
    }

    public String getText() {
        return text;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getZ() {
        return z;
    }

    public int getMaxDistance() {
        return maxDistance;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public boolean canEqual(Object other) {
        return other instanceof RenderLabelEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof RenderLabelEvent)) return false;
        RenderLabelEvent that = (RenderLabelEvent) other;
        if (!that.canEqual(this)
                || Double.compare(getX(), that.getX()) != 0
                || Double.compare(getY(), that.getY()) != 0
                || Double.compare(getZ(), that.getZ()) != 0
                || getMaxDistance() != that.getMaxDistance()
                || isCancelled() != that.isCancelled()) return false;
        Entity entity = getEntity();
        Entity otherEntity = that.getEntity();
        if (entity == null ? otherEntity != null : !entity.equals(otherEntity)) return false;
        return Objects.equals(getText(), that.getText());
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + Double.hashCode(getX());
        result = result * 59 + Double.hashCode(getY());
        result = result * 59 + Double.hashCode(getZ());
        result = result * 59 + getMaxDistance();
        result = result * 59 + (isCancelled() ? 79 : 97);
        Entity entity = getEntity();
        result = result * 59 + (entity == null ? 43 : entity.hashCode());
        String text = getText();
        result = result * 59 + (text == null ? 43 : text.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "RenderLabelEvent(entity=" + getEntity()
                + ", text=" + getText()
                + ", x=" + getX()
                + ", y=" + getY()
                + ", z=" + getZ()
                + ", maxDistance=" + getMaxDistance()
                + ", cancelled=" + isCancelled() + ")";
    }
}
