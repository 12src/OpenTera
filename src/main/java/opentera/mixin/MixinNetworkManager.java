package opentera.mixin;

import io.netty.channel.ChannelHandlerContext;
import io.netty.util.concurrent.GenericFutureListener;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import opentera.event.PacketDispatchEvent;
import opentera.event.PacketReceiveEvent;
import opentera.event.PacketSendEvent;
import opentera.util.ModuleUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NetworkManager.class)
public class MixinNetworkManager {

    @Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/Packet;)V", at = @At("HEAD"), cancellable = true)
    public void onPacketReceive(ChannelHandlerContext context, Packet<?> packet, CallbackInfo callback) {
        PacketReceiveEvent event = new PacketReceiveEvent(packet);
        ModuleUtils.events().post(event);
        if (event.isCancelled()) callback.cancel();
    }

    @Inject(method = "sendPacket(Lnet/minecraft/network/Packet;)V", at = @At("HEAD"), cancellable = true)
    public void onPacketSend(Packet<?> packet, CallbackInfo callback) {
        PacketSendEvent event = new PacketSendEvent(packet);
        ModuleUtils.events().post(event);
        if (event.isCancelled()) callback.cancel();
    }

    @Inject(method = "dispatchPacket(Lnet/minecraft/network/Packet;[Lio/netty/util/concurrent/GenericFutureListener;)V", at = @At("HEAD"))
    public void onPacketDispatch(Packet<?> packet, GenericFutureListener<?>[] listeners, CallbackInfo callback) {
        ModuleUtils.events().post(new PacketDispatchEvent(packet));
    }
}
