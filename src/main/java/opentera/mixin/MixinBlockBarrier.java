package opentera.mixin;

import net.minecraft.block.BlockBarrier;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumWorldBlockLayer;
import opentera.event.EventBus;
import opentera.event.render.BarrierRenderEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBarrier.class)
public class MixinBlockBarrier {

    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    public void onBarrierRenderType(CallbackInfoReturnable<Integer> callback) {
        IBlockState state = getBarrierAppearance();
        if (state != null) callback.setReturnValue(state.getBlock().getRenderType());
    }

    public boolean canRenderInLayer(EnumWorldBlockLayer layer) {
        IBlockState state = getBarrierAppearance();
        return state == null ? layer == EnumWorldBlockLayer.SOLID : state.getBlock().canRenderInLayer(layer);
    }

    private static IBlockState getBarrierAppearance() {
        BarrierRenderEvent event = new BarrierRenderEvent(null);
        EventBus.CLIENT.post(event);
        return event.getState();
    }
}
