package opentera.module.pit.tracking;

import net.minecraft.util.Vec3;

public class VenomRay {
    private final Vec3 start;
    private final Vec3 end;

    public VenomRay(Vec3 start, Vec3 end) {
        this.start = start;
        this.end = end;
    }

    public Vec3 getStart() {
        return start;
    }

    public Vec3 getEnd() {
        return end;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof VenomRay)) return false;
        VenomRay that = (VenomRay) other;
        if (!that.canEqual(this)) return false;
        Vec3 start = getStart();
        Vec3 otherStart = that.getStart();
        if (start == null ? otherStart != null : !start.equals(otherStart)) return false;
        Vec3 end = getEnd();
        Vec3 otherEnd = that.getEnd();
        return end == null ? otherEnd == null : end.equals(otherEnd);
    }

    public boolean canEqual(Object other) {
        return other instanceof VenomRay;
    }

    @Override
    public int hashCode() {
        Vec3 start = getStart();
        int result = 59 + (start == null ? 43 : start.hashCode());
        Vec3 end = getEnd();
        return result * 59 + (end == null ? 43 : end.hashCode());
    }

    @Override
    public String toString() {
        return "VenomTimer.Ray(start=" + getStart()
                + ", end=" + getEnd() + ")";
    }
}
