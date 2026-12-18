package opentera.mixin;

import net.minecraft.block.Block;
import net.minecraft.block.BlockBarrier;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.IBlockAccess;
import opentera.event.BarrierSideRenderEvent;
import opentera.util.ModuleUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Block.class)
public class MixinBlock {

    @Inject(method = "shouldSideBeRendered", at = @At("HEAD"), cancellable = true)
    public void onBarrierSide(IBlockAccess access, BlockPos pos, EnumFacing side,
            CallbackInfoReturnable<Boolean> callback) {
        if (!((Object) this instanceof BlockBarrier)) return;
        if (access.getBlockState(pos).getBlock() instanceof BlockBarrier) {
            callback.setReturnValue(false);
            return;
        }
        BarrierSideRenderEvent event = new BarrierSideRenderEvent(pos.offset(side.getOpposite()), true);
        ModuleUtils.events().post(event);
        if (!event.isVisible()) callback.setReturnValue(false);
    }
}
