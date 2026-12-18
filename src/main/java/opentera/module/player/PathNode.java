package opentera.module.player;

import net.minecraft.util.BlockPos;

final class PathNode {
    final BlockPos pos;
    final int cost;
    final double distance;
    final boolean deferred;
    final double preference;

    PathNode(BlockPos pos, int cost, double distance, boolean deferred, double preference) {
        this.pos = pos;
        this.cost = cost;
        this.distance = distance;
        this.deferred = deferred;
        this.preference = preference;
    }

    double priority() {
        return cost + distance + (deferred ? 1 : 0) + preference;
    }
}
