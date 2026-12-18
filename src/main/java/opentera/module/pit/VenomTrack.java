package opentera.module.pit;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import net.minecraft.util.AxisAlignedBB;

public class VenomTrack {
    private final Deque<AxisAlignedBB> boxes = new ArrayDeque<>();
    private final Deque<VenomRay> rays = new ArrayDeque<>();
    private int hits;
    private int hitTick = -66;
    private int swingTick = -5;
    private boolean sprinting;
    private int sprintTick = -1;

    public Deque<AxisAlignedBB> getBoxes() {
        return boxes;
    }

    public Deque<VenomRay> getRays() {
        return rays;
    }

    public int getHits() {
        return hits;
    }

    public void setHits(int hits) {
        this.hits = hits;
    }

    public int getHitTick() {
        return hitTick;
    }

    public void setHitTick(int hitTick) {
        this.hitTick = hitTick;
    }

    public int getSwingTick() {
        return swingTick;
    }

    public void setSwingTick(int swingTick) {
        this.swingTick = swingTick;
    }

    public boolean isSprinting() {
        return sprinting;
    }

    public void setSprinting(boolean sprinting) {
        this.sprinting = sprinting;
    }

    public int getSprintTick() {
        return sprintTick;
    }

    public void setSprintTick(int sprintTick) {
        this.sprintTick = sprintTick;
    }

    public VenomTrack() {}

    public int recentHits(int tick) {
        return tick - hitTick > 65 ? 0 : hits;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof VenomTrack)) return false;
        VenomTrack that = (VenomTrack) other;
        return that.canEqual(this)
                && getHits() == that.getHits()
                && getHitTick() == that.getHitTick()
                && getSwingTick() == that.getSwingTick()
                && isSprinting() == that.isSprinting()
                && getSprintTick() == that.getSprintTick()
                && Objects.equals(getBoxes(), that.getBoxes())
                && Objects.equals(getRays(), that.getRays());
    }

    public boolean canEqual(Object other) {
        return other instanceof VenomTrack;
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + getHits();
        result = result * 59 + getHitTick();
        result = result * 59 + getSwingTick();
        result = result * 59 + (isSprinting() ? 79 : 97);
        result = result * 59 + getSprintTick();
        result = result * 59 + (getBoxes() == null ? 43 : getBoxes().hashCode());
        result = result * 59 + (getRays() == null ? 43 : getRays().hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "VenomTimer.Track(boxes=" + getBoxes()
                + ", rays=" + getRays()
                + ", hits=" + getHits()
                + ", hitTick=" + getHitTick()
                + ", swingTick=" + getSwingTick()
                + ", sprinting=" + isSprinting()
                + ", sprintTick=" + getSprintTick() + ")";
    }
}
