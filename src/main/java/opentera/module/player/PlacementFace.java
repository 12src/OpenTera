package opentera.module.player;

import java.util.List;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3;

final class PlacementFace {
    final BlockPos against;
    final EnumFacing side;
    final List<Vec3> points;

    PlacementFace(BlockPos against, EnumFacing side, List<Vec3> points) {
        this.against = against;
        this.side = side;
        this.points = points;
    }
}
