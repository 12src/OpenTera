package opentera.mixin;

import net.minecraft.network.handshake.client.C00Handshake;
import opentera.event.EventBus;
import opentera.event.network.HandshakeEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(C00Handshake.class)
public class MixinC00Handshake {

    @ModifyArg(method = "writePacketData", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/PacketBuffer;writeString(Ljava/lang/String;)Lnet/minecraft/network/PacketBuffer;"))
    public String getHandshakeAddress(String address) {
        HandshakeEvent event = new HandshakeEvent(address);
        EventBus.CLIENT.post(event);
        return event.getIp();
    }
}
