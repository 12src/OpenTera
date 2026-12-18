package opentera.mixin;

import net.minecraft.block.BlockBarrier;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BlockModelShapes;
import net.minecraft.client.resources.model.IBakedModel;
import opentera.event.BarrierRenderEvent;
import opentera.util.ModuleUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockModelShapes.class)
public class MixinBlockModelShapes {

    @Inject(method = "getModelForState", at = @At("HEAD"), cancellable = true)
    public void onBarrierModel(IBlockState state, CallbackInfoReturnable<IBakedModel> callback) {
        if (!(state.getBlock() instanceof BlockBarrier)) return;
        BarrierRenderEvent event = new BarrierRenderEvent(null);
        ModuleUtils.events().post(event);
        if (event.getState() != null) {
            callback.setReturnValue(((BlockModelShapes) (Object) this).getModelForState(event.getState()));
        }
    }
}
