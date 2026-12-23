package opentera.event.render;

import net.minecraft.block.state.IBlockState;

public class BarrierRenderEvent {
    private IBlockState state;

    public BarrierRenderEvent(IBlockState state) {
        this.state = state;
    }

    public IBlockState getState() {
        return state;
    }

    public void setState(IBlockState state) {
        this.state = state;
    }

    public boolean canEqual(Object other) {
        return other instanceof BarrierRenderEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof BarrierRenderEvent)) return false;
        BarrierRenderEvent that = (BarrierRenderEvent) other;
        if (!that.canEqual(this)) return false;
        IBlockState state = getState();
        IBlockState otherState = that.getState();
        return state == null ? otherState == null : state.equals(otherState);
    }

    @Override
    public int hashCode() {
        int result = 1;
        IBlockState state = getState();
        result = result * 59 + (state == null ? 43 : state.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "BarrierRenderEvent(state=" + getState() + ")";
    }
}
