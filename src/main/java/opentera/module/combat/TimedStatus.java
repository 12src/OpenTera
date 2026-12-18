package opentera.module.combat;

import net.minecraft.network.play.server.S19PacketEntityStatus;

final class TimedStatus {
    final S19PacketEntityStatus packet;
    final double time;

    TimedStatus(S19PacketEntityStatus packet, double time) {
        this.packet = packet;
        this.time = time;
    }
}
