package opentera.mixin;

import net.minecraft.client.settings.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = KeyBinding.class)
public interface AccessorKeyBinding {
    @Accessor(value = "pressTime")
    int getPressTime();

    @Accessor(value = "pressTime")
    void setPressTime(int value);
}
