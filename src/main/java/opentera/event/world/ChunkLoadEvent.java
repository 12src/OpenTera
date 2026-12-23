package opentera.event.world;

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
        if (!that.canEqual(this)) return false;
        Chunk chunk = getChunk();
        Chunk otherChunk = that.getChunk();
        return chunk == null ? otherChunk == null : chunk.equals(otherChunk);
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
