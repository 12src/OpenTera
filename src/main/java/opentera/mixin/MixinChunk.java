package opentera.mixin;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.chunk.Chunk;
import opentera.event.BlockUpdateEvent;
import opentera.event.ChunkLoadEvent;
import opentera.event.ChunkUnloadEvent;
import opentera.util.ModuleUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Chunk.class)
public class MixinChunk {

    @Inject(method = "fillChunk", at = @At("TAIL"))
    public void onChunkLoad(byte[] data, int availableSections, boolean groundUp, CallbackInfo callback) {
        ModuleUtils.events().post(new ChunkLoadEvent((Chunk) (Object) this));
    }

    @Inject(method = "onChunkUnload", at = @At("TAIL"))
    public void onChunkUnload(CallbackInfo callback) {
        ModuleUtils.events().post(new ChunkUnloadEvent((Chunk) (Object) this));
    }

    @Inject(method = "setBlockState", at = @At("RETURN"))
    public void onBlockUpdate(BlockPos pos, IBlockState state, CallbackInfoReturnable<IBlockState> callback) {
        ModuleUtils.events().post(new BlockUpdateEvent(pos));
    }
}
