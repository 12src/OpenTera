package opentera.mixin;

import io.netty.channel.ChannelHandlerContext;
import io.netty.util.concurrent.GenericFutureListener;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import opentera.event.EventBus;
import opentera.event.network.PacketDispatchEvent;
import opentera.event.network.PacketReceiveEvent;
import opentera.event.network.PacketSendEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NetworkManager.class)
public class MixinNetworkManager {

    @Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/Packet;)V", at = @At("HEAD"), cancellable = true)
    public void onPacketReceive(ChannelHandlerContext context, Packet<?> packet, CallbackInfo callback) {
        PacketReceiveEvent event = new PacketReceiveEvent(packet);
        EventBus.CLIENT.post(event);
        if (event.isCancelled()) callback.cancel();
    }

    @Inject(method = "sendPacket(Lnet/minecraft/network/Packet;)V", at = @At("HEAD"), cancellable = true)
    public void onPacketSend(Packet<?> packet, CallbackInfo callback) {
        PacketSendEvent event = new PacketSendEvent(packet);
        EventBus.CLIENT.post(event);
        if (event.isCancelled()) callback.cancel();
    }

    @Inject(method = "dispatchPacket(Lnet/minecraft/network/Packet;[Lio/netty/util/concurrent/GenericFutureListener;)V", at = @At("HEAD"))
    public void onPacketDispatch(Packet<?> packet, GenericFutureListener<?>[] listeners, CallbackInfo callback) {
        EventBus.CLIENT.post(new PacketDispatchEvent(packet));
    }
}
