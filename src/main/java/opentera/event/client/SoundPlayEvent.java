package opentera.event.client;

import net.minecraft.client.audio.ISound;

public class SoundPlayEvent {
    private final ISound sound;
    private boolean cancelled;

    public SoundPlayEvent(ISound sound) {
        this.sound = sound;
    }

    public ISound getSound() {
        return sound;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public boolean canEqual(Object other) {
        return other instanceof SoundPlayEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof SoundPlayEvent)) return false;
        SoundPlayEvent that = (SoundPlayEvent) other;
        if (!that.canEqual(this) || isCancelled() != that.isCancelled()) return false;
        ISound sound = getSound();
        ISound otherSound = that.getSound();
        return sound == null ? otherSound == null : sound.equals(otherSound);
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + (isCancelled() ? 79 : 97);
        ISound sound = getSound();
        result = result * 59 + (sound == null ? 43 : sound.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "SoundPlayEvent(sound=" + getSound() + ", cancelled=" + isCancelled() + ")";
    }
}
