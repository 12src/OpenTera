package opentera.module.visuals;

import net.minecraft.entity.projectile.EntityArrow;

public final class CombatShot {
    private final EntityArrow arrow;
    private final int tick;
    private boolean grounded;
    private boolean nearEntity;

    public CombatShot(EntityArrow arrow, int tick) {
        this.arrow = arrow;
        this.tick = tick;
    }

    public EntityArrow getArrow() {
        return arrow;
    }

    public int getTick() {
        return tick;
    }

    public boolean isGrounded() {
        return grounded;
    }

    public void setGrounded(boolean grounded) {
        this.grounded = grounded;
    }

    public boolean isNearEntity() {
        return nearEntity;
    }

    public void setNearEntity(boolean nearEntity) {
        this.nearEntity = nearEntity;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof CombatShot)) return false;
        CombatShot that = (CombatShot) other;
        if (getTick() != that.getTick() || isGrounded() != that.isGrounded()
                || isNearEntity() != that.isNearEntity()) return false;
        EntityArrow arrow = getArrow();
        EntityArrow otherArrow = that.getArrow();
        return arrow == null ? otherArrow == null : arrow.equals(otherArrow);
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + getTick();
        result = result * 59 + (isGrounded() ? 79 : 97);
        result = result * 59 + (isNearEntity() ? 79 : 97);
        result = result * 59 + (getArrow() == null ? 43 : getArrow().hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "CombatHud.Shot(arrow=" + getArrow()
                + ", tick=" + getTick()
                + ", grounded=" + isGrounded()
                + ", nearEntity=" + isNearEntity() + ")";
    }
}
