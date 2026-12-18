package opentera.event;

import java.util.Objects;
import net.minecraft.world.chunk.Chunk;

public class ChunkLoadEvent {
    private final Chunk chunk;

    public ChunkLoadEvent(Chunk chunk) {
        this.chunk = chunk;
    }

    public Chunk getChunk() {
        return chunk;
    }

    public boolean canEqual(Object other) {
        return other instanceof ChunkLoadEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof ChunkLoadEvent)) return false;
        ChunkLoadEvent that = (ChunkLoadEvent) other;
        return that.canEqual(this)
                && Objects.equals(getChunk(), that.getChunk());
    }

    @Override
    public int hashCode() {
        int result = 1;
        Chunk chunk = getChunk();
        result = result * 59 + (chunk == null ? 43 : chunk.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "ChunkLoadEvent(chunk=" + getChunk() + ")";
    }
}
