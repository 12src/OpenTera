package opentera.mixin;

import java.util.UUID;
import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = EntityLivingBase.class)
public interface AccessorEntityLivingBase {
    @Accessor(value = "sprintingSpeedBoostModifierUUID")
    static UUID getSprintingSpeedBoostModifierUuid() {
        throw new AssertionError();
    }
}
