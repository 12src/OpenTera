package opentera.mixin;

import io.netty.util.concurrent.GenericFutureListener;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = NetworkManager.class)
public interface AccessorNetworkManager {
    @Invoker(value = "dispatchPacket")
    void dispatchPacket(Packet packet, GenericFutureListener[] listeners);
}
