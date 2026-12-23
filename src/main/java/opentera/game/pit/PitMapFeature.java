package opentera.game.pit;

import net.minecraft.util.BlockPos;

public enum PitMapFeature {
    SEWER(PitMapType.GENESIS, new BlockPos(-125, 20, -55), new BlockPos(-20, 40, 40), false, "§3§lSewer"),
    ANGEL_SPAWN(PitMapType.GENESIS, new BlockPos(-80, 60, 60), new BlockPos(-60, 80, 80), true, "§bAngel"),
    DEMON_SPAWN(PitMapType.GENESIS, new BlockPos(60, 60, -80), new BlockPos(85, 80, -55), true, "§cDemon");

    private final PitMapType map;
    private final BlockPos min;
    private final BlockPos max;
    private final boolean spawn;
    private final String label;

    PitMapFeature(PitMapType map, BlockPos min, BlockPos max, boolean spawn, String label) {
        this.map = map;
        this.min = min;
        this.max = max;
        this.spawn = spawn;
        this.label = label;
    }

    public boolean contains(double x, double y, double z) {
        return x >= min.getX() && x <= max.getX() && y >= min.getY() && y <= max.getY()
                && z >= min.getZ() && z <= max.getZ();
    }

    public PitMapType getMap() {
        return map;
    }

    public BlockPos getMin() {
        return min;
    }

    public BlockPos getMax() {
        return max;
    }

    public boolean isSpawn() {
        return spawn;
    }

    public String getLabel() {
        return label;
    }
}
