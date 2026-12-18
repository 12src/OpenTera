package opentera.event;

import java.util.Map;
import java.util.Objects;

public class ModListEvent {
    private final Map<String, String> mods;

    public ModListEvent(Map<String, String> mods) {
        this.mods = mods;
    }

    public Map<String, String> getMods() {
        return mods;
    }

    public boolean canEqual(Object other) {
        return other instanceof ModListEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof ModListEvent)) return false;
        ModListEvent that = (ModListEvent) other;
        return that.canEqual(this)
                && Objects.equals(getMods(), that.getMods());
    }

    @Override
    public int hashCode() {
        int result = 1;
        Map<String, String> mods = getMods();
        result = result * 59 + (mods == null ? 43 : mods.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "ModListEvent(mods=" + getMods() + ")";
    }
}
