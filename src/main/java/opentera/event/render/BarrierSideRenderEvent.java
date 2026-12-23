package opentera.event.render;

import net.minecraft.util.BlockPos;

public class BarrierSideRenderEvent {
    private final BlockPos pos;
    private boolean visible;

    public BarrierSideRenderEvent(BlockPos pos, boolean visible) {
        this.pos = pos;
        this.visible = visible;
    }

    public BlockPos getPos() {
        return pos;
    }

    public boolean isVisible() {
        return visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    public boolean canEqual(Object other) {
        return other instanceof BarrierSideRenderEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof BarrierSideRenderEvent)) return false;
        BarrierSideRenderEvent that = (BarrierSideRenderEvent) other;
        if (!that.canEqual(this) || isVisible() != that.isVisible()) return false;
        BlockPos pos = getPos();
        BlockPos otherPos = that.getPos();
        return pos == null ? otherPos == null : pos.equals(otherPos);
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + (isVisible() ? 79 : 97);
        BlockPos pos = getPos();
        result = result * 59 + (pos == null ? 43 : pos.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "BarrierSideRenderEvent(pos=" + getPos() + ", visible=" + isVisible() + ")";
    }
}
