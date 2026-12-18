package opentera.module.visuals;

import net.minecraft.entity.Entity;

public class NametagLabel {
    private final Entity entity;
    private final String text;
    private final double x;
    private final double y;
    private final double z;
    private final float scale;

    public NametagLabel(Entity entity, String text, double x, double y, double z, float scale) {
        this.entity = entity;
        this.text = text;
        this.x = x;
        this.y = y;
        this.z = z;
        this.scale = scale;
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

    public float getScale() {
        return scale;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof NametagLabel)) return false;
        NametagLabel that = (NametagLabel) other;
        if (!that.canEqual(this)
                || Double.compare(getX(), that.getX()) != 0
                || Double.compare(getY(), that.getY()) != 0
                || Double.compare(getZ(), that.getZ()) != 0
                || Float.compare(getScale(), that.getScale()) != 0) return false;
        Entity entity = getEntity();
        Entity otherEntity = that.getEntity();
        if (entity == null ? otherEntity != null : !entity.equals(otherEntity)) return false;
        String text = getText();
        String otherText = that.getText();
        return text == null ? otherText == null : text.equals(otherText);
    }

    public boolean canEqual(Object other) {
        return other instanceof NametagLabel;
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + Double.hashCode(getX());
        result = result * 59 + Double.hashCode(getY());
        result = result * 59 + Double.hashCode(getZ());
        result = result * 59 + Float.hashCode(getScale());
        Entity entity = getEntity();
        result = result * 59 + (entity == null ? 43 : entity.hashCode());
        String text = getText();
        result = result * 59 + (text == null ? 43 : text.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "Nametag.Label(entity=" + getEntity()
                + ", text=" + getText()
                + ", x=" + getX()
                + ", y=" + getY()
                + ", z=" + getZ()
                + ", scale=" + getScale() + ")";
    }
}
