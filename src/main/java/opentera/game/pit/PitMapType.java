package opentera.game.pit;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;

public enum PitMapType {
    ABYSS(114, 30, 82, 9.9, new BlockPos(-14, 115, 0), Blocks.log,
            "§a§lSeaweed", "§3§lShipwreck", "§6§lTemple", "§c§lGeyser"),
    GENESIS(86, 30, 43, 10.9, new BlockPos(-19, 87, 0), Blocks.stone,
            "§6§lBadlands", "§d§lPalace", "§c§lFortress", "§a§lGarden"),
    SEASONS(114, 30, 82, 9.9, new BlockPos(-17, 115, 0), Blocks.planks,
            "§e§lSummer", "§d§lSpring", "§6§lAutumn", "§b§lWinter"),
    ELEMENTS(114, 30, 82, 9.9, new BlockPos(-14, 118, -1), Blocks.stained_glass,
            "§9§lWater", "§b§lSky", "§6§lMountains", "§c§lLava"),
    CASTLE(95, 30, 71, 9.9, new BlockPos(-16, 96, 0), Blocks.stonebrick,
            "§a§lForest", "§c§lPort", "§6§lFarms", "§b§lCity");

    private final int spawnY;
    private final int spawnRadius;
    private final int ringY;
    private final double ringRadius;
    private final BlockPos marker;
    private final Block markerBlock;
    private final String northwest;
    private final String southwest;
    private final String northeast;
    private final String southeast;
    private final Set<BlockPos> ring;

    PitMapType(int spawnY, int spawnRadius, int ringY, double ringRadius, BlockPos marker, Block markerBlock,
               String northwest, String southwest, String northeast, String southeast) {
        this.spawnY = spawnY;
        this.spawnRadius = spawnRadius;
        this.ringY = ringY;
        this.ringRadius = ringRadius;
        this.marker = marker;
        this.markerBlock = markerBlock;
        this.northwest = northwest;
        this.southwest = southwest;
        this.northeast = northeast;
        this.southeast = southeast;
        ring = buildRing(ringY, ringRadius);
    }

    private static Set<BlockPos> buildRing(int y, double radius) {
        Set<BlockPos> disk = new HashSet<>();
        int limit = MathHelper.ceiling_double_int(radius + 1);
        for (int x = -limit; x <= limit; x++) {
            for (int z = -limit; z <= limit; z++) {
                double dx = x - 0.5;
                double dz = z - 0.5;
                if (dx * dx + dz * dz <= radius * radius) disk.add(new BlockPos(x, y, z));
            }
        }
        Set<BlockPos> edge = new HashSet<>();
        for (BlockPos pos : disk) {
            for (EnumFacing side : EnumFacing.HORIZONTALS) {
                if (!disk.contains(pos.offset(side))) {
                    edge.add(pos);
                    break;
                }
            }
        }
        return edge;
    }

    public String regionAt(double x, double y, double z) {
        for (PitMapFeature feature : PitMapFeature.values()) {
            if (feature.getMap() == this && feature.contains(x, y, z)) return feature.getLabel();
        }
        if (x * x + z * z < 900) return "§f§lMid";
        if (x < 0) return z < 0 ? northwest : southwest;
        return z < 0 ? northeast : southeast;
    }

    public int getSpawnY() {
        return spawnY;
    }

    public int getSpawnRadius() {
        return spawnRadius;
    }

    public int getRingY() {
        return ringY;
    }

    public double getRingRadius() {
        return ringRadius;
    }

    public BlockPos getMarker() {
        return marker;
    }

    public Block getMarkerBlock() {
        return markerBlock;
    }

    public String getNorthwest() {
        return northwest;
    }

    public String getSouthwest() {
        return southwest;
    }

    public String getNortheast() {
        return northeast;
    }

    public String getSoutheast() {
        return southeast;
    }

    public Set<BlockPos> getRing() {
        return ring;
    }
}
