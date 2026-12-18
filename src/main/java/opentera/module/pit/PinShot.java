package opentera.module.pit;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.util.Vec3;

public class PinShot {
    private final EntityArrow arrow;
    private final int duration;
    private final List<Vec3> trajectory;
    private final List<Vec3> path = new ArrayList<>();
    private int age;
    private int deathTick = -1;

    public PinShot(EntityArrow arrow, int duration, List<Vec3> trajectory) {
        this.arrow = arrow;
        this.duration = duration;
        this.trajectory = trajectory;
    }

    public EntityArrow getArrow() {
        return arrow;
    }

    public int getDuration() {
        return duration;
    }

    public List<Vec3> getTrajectory() {
        return trajectory;
    }

    public List<Vec3> getPath() {
        return path;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public int getDeathTick() {
        return deathTick;
    }

    public void setDeathTick(int deathTick) {
        this.deathTick = deathTick;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof PinShot)) return false;
        PinShot that = (PinShot) other;
        return that.canEqual(this)
                && getDuration() == that.getDuration()
                && getAge() == that.getAge()
                && getDeathTick() == that.getDeathTick()
                && Objects.equals(getArrow(), that.getArrow())
                && Objects.equals(getTrajectory(), that.getTrajectory())
                && Objects.equals(getPath(), that.getPath());
    }

    public boolean canEqual(Object other) {
        return other instanceof PinShot;
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + getDuration();
        result = result * 59 + getAge();
        result = result * 59 + getDeathTick();
        result = result * 59 + (getArrow() == null ? 43 : getArrow().hashCode());
        result = result * 59 + (getTrajectory() == null ? 43 : getTrajectory().hashCode());
        result = result * 59 + (getPath() == null ? 43 : getPath().hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "PinTimer.Shot(arrow=" + getArrow()
                + ", duration=" + getDuration()
                + ", trajectory=" + getTrajectory()
                + ", path=" + getPath()
                + ", age=" + getAge()
                + ", deathTick=" + getDeathTick() + ")";
    }
}
