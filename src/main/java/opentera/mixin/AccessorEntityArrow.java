package opentera.mixin;

import net.minecraft.entity.projectile.EntityArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = EntityArrow.class)
public interface AccessorEntityArrow {
    @Accessor(value = "inGround")
    boolean isInGround();
}
