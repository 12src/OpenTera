package opentera.event;

import java.util.Objects;
import net.minecraft.client.particle.EntityFX;

public class ParticleSpawnEvent {
    private final EntityFX particle;

    public ParticleSpawnEvent(EntityFX particle) {
        this.particle = particle;
    }

    public EntityFX getParticle() {
        return particle;
    }

    public boolean canEqual(Object other) {
        return other instanceof ParticleSpawnEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof ParticleSpawnEvent)) return false;
        ParticleSpawnEvent that = (ParticleSpawnEvent) other;
        return that.canEqual(this)
                && Objects.equals(getParticle(), that.getParticle());
    }

    @Override
    public int hashCode() {
        int result = 1;
        EntityFX particle = getParticle();
        result = result * 59 + (particle == null ? 43 : particle.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "ParticleSpawnEvent(particle=" + getParticle() + ")";
    }
}
