package opentera.mixin;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.chunk.Chunk;
import opentera.event.EventBus;
import opentera.event.world.BlockUpdateEvent;
import opentera.event.world.ChunkLoadEvent;
import opentera.event.world.ChunkUnloadEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Chunk.class)
public class MixinChunk {

    @Inject(method = "fillChunk", at = @At("TAIL"))
    public void onChunkLoad(byte[] data, int availableSections, boolean groundUp, CallbackInfo callback) {
        EventBus.CLIENT.post(new ChunkLoadEvent((Chunk) (Object) this));
    }

    @Inject(method = "onChunkUnload", at = @At("TAIL"))
    public void onChunkUnload(CallbackInfo callback) {
        EventBus.CLIENT.post(new ChunkUnloadEvent((Chunk) (Object) this));
    }

    @Inject(method = "setBlockState", at = @At("RETURN"))
    public void onBlockUpdate(BlockPos pos, IBlockState state, CallbackInfoReturnable<IBlockState> callback) {
        EventBus.CLIENT.post(new BlockUpdateEvent(pos));
    }
}
