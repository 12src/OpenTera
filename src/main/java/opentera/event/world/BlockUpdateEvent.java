package opentera.event.world;

import net.minecraft.util.BlockPos;

public class BlockUpdateEvent {
    private final BlockPos pos;

    public BlockUpdateEvent(BlockPos pos) {
        this.pos = pos;
    }

    public BlockPos getPos() {
        return pos;
    }

    public boolean canEqual(Object other) {
        return other instanceof BlockUpdateEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof BlockUpdateEvent)) return false;
        BlockUpdateEvent that = (BlockUpdateEvent) other;
        if (!that.canEqual(this)) return false;
        BlockPos pos = getPos();
        BlockPos otherPos = that.getPos();
        return pos == null ? otherPos == null : pos.equals(otherPos);
    }

    @Override
    public int hashCode() {
        int result = 1;
        BlockPos pos = getPos();
        result = result * 59 + (pos == null ? 43 : pos.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "BlockUpdateEvent(pos=" + getPos() + ")";
    }
}
