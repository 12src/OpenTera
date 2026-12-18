package opentera.module.player;

import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;

final class PlacementAim {
    final BlockPos against;
    final EnumFacing side;
    final float yaw;
    final float pitch;
    int pathLength;
    int pathIndex;

    PlacementAim(BlockPos against, EnumFacing side, float yaw, float pitch) {
        this.against = against;
        this.side = side;
        this.yaw = yaw;
        this.pitch = pitch;
    }
}
