package opentera.module.pit.tracking;

import java.util.ArrayList;
import java.util.List;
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
        if (!that.canEqual(this) || getDuration() != that.getDuration()
                || getAge() != that.getAge() || getDeathTick() != that.getDeathTick()) return false;
        EntityArrow arrow = getArrow();
        EntityArrow otherArrow = that.getArrow();
        if (arrow == null ? otherArrow != null : !arrow.equals(otherArrow)) return false;
        List<Vec3> trajectory = getTrajectory();
        List<Vec3> otherTrajectory = that.getTrajectory();
        if (trajectory == null ? otherTrajectory != null : !trajectory.equals(otherTrajectory)) return false;
        List<Vec3> path = getPath();
        List<Vec3> otherPath = that.getPath();
        return path == null ? otherPath == null : path.equals(otherPath);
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
        EntityArrow arrow = getArrow();
        result = result * 59 + (arrow == null ? 43 : arrow.hashCode());
        List<Vec3> trajectory = getTrajectory();
        result = result * 59 + (trajectory == null ? 43 : trajectory.hashCode());
        List<Vec3> path = getPath();
        result = result * 59 + (path == null ? 43 : path.hashCode());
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
