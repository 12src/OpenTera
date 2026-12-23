package opentera.event.gui;

public class ExperienceEvent {
    private int level;
    private float progress;

    public ExperienceEvent(int level, float progress) {
        this.level = level;
        this.progress = progress;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public float getProgress() {
        return progress;
    }

    public void setProgress(float progress) {
        this.progress = progress;
    }

    public boolean canEqual(Object other) {
        return other instanceof ExperienceEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof ExperienceEvent)) return false;
        ExperienceEvent that = (ExperienceEvent) other;
        return that.canEqual(this)
                && getLevel() == that.getLevel()
                && Float.compare(getProgress(), that.getProgress()) == 0;
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + getLevel();
        result = result * 59 + Float.hashCode(getProgress());
        return result;
    }

    @Override
    public String toString() {
        return "ExperienceEvent(level=" + getLevel() + ", progress=" + getProgress() + ")";
    }
}
