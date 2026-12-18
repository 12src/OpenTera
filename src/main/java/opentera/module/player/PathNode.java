package opentera.module.player;

import net.minecraft.util.BlockPos;

final class PathNode {
    final BlockPos pos;
    final int cost;
    final double heuristic;
    final boolean turned;
    final double bias;

    PathNode(BlockPos pos, int cost, double heuristic, boolean turned, double bias) {
        this.pos = pos;
        this.cost = cost;
        this.heuristic = heuristic;
        this.turned = turned;
        this.bias = bias;
    }
}
