package opentera.module.pit.swap;

import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.util.ResourceLocation;
import opentera.config.IntOption;

final class SwapSound extends PositionedSoundRecord {
    private final IntOption volume;

    SwapSound(IntOption volume, ResourceLocation location, float soundVolume, float pitch,
            float x, float y, float z) {
        super(location, soundVolume, pitch, x, y, z);
        this.volume = volume;
    }

    @Override
    public float getVolume() {
        return volume.get() / 100.0F;
    }

    @Override
    public ISound.AttenuationType getAttenuationType() {
        return ISound.AttenuationType.NONE;
    }
}
