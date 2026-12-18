package opentera.module.pit;

import java.util.Objects;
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
        return that.canEqual(this)
                && Objects.equals(getStart(), that.getStart())
                && Objects.equals(getEnd(), that.getEnd());
    }

    public boolean canEqual(Object other) {
        return other instanceof VenomRay;
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + (getStart() == null ? 43 : getStart().hashCode());
        result = result * 59 + (getEnd() == null ? 43 : getEnd().hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "VenomTimer.Ray(start=" + getStart()
                + ", end=" + getEnd() + ")";
    }
}
