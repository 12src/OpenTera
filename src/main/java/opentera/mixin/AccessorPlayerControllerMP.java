package opentera.mixin;

import net.minecraft.client.multiplayer.PlayerControllerMP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = PlayerControllerMP.class)
public interface AccessorPlayerControllerMP {
    @Accessor(value = "currentPlayerItem")
    int getCurrentPlayerItem();

    @Accessor(value = "isHittingBlock")
    boolean isHittingBlock();

    @Invoker(value = "syncCurrentPlayItem")
    void syncCurrentPlayItem();
}
