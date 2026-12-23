package opentera.event.render;

import net.minecraft.entity.EntityLivingBase;

public class RenderNameEvent {
    private final EntityLivingBase entity;
    private boolean sneaking;
    private float range;
    private boolean invisible;

    public RenderNameEvent(EntityLivingBase entity, boolean sneaking, float range, boolean invisible) {
        this.entity = entity;
        this.sneaking = sneaking;
        this.range = range;
        this.invisible = invisible;
    }

    public EntityLivingBase getEntity() {
        return entity;
    }

    public boolean isSneaking() {
        return sneaking;
    }

    public void setSneaking(boolean sneaking) {
        this.sneaking = sneaking;
    }

    public float getRange() {
        return range;
    }

    public void setRange(float range) {
        this.range = range;
    }

    public boolean isInvisible() {
        return invisible;
    }

    public void setInvisible(boolean invisible) {
        this.invisible = invisible;
    }

    public boolean canEqual(Object other) {
        return other instanceof RenderNameEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof RenderNameEvent)) return false;
        RenderNameEvent that = (RenderNameEvent) other;
        if (!that.canEqual(this)
                || isSneaking() != that.isSneaking()
                || Float.compare(getRange(), that.getRange()) != 0
                || isInvisible() != that.isInvisible()) return false;
        EntityLivingBase entity = getEntity();
        EntityLivingBase otherEntity = that.getEntity();
        return entity == null ? otherEntity == null : entity.equals(otherEntity);
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + (isSneaking() ? 79 : 97);
        result = result * 59 + Float.hashCode(getRange());
        result = result * 59 + (isInvisible() ? 79 : 97);
        EntityLivingBase entity = getEntity();
        result = result * 59 + (entity == null ? 43 : entity.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "RenderNameEvent(entity=" + getEntity()
                + ", sneaking=" + isSneaking()
                + ", range=" + getRange()
                + ", invisible=" + isInvisible() + ")";
    }
}
