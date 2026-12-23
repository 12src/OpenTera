package opentera.event.network;

import net.minecraft.network.Packet;

public class PacketDispatchEvent {
    private final Packet<?> packet;

    public PacketDispatchEvent(Packet<?> packet) {
        this.packet = packet;
    }

    public Packet<?> getPacket() {
        return packet;
    }

    public boolean canEqual(Object other) {
        return other instanceof PacketDispatchEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof PacketDispatchEvent)) return false;
        PacketDispatchEvent that = (PacketDispatchEvent) other;
        if (!that.canEqual(this)) return false;
        Packet<?> packet = getPacket();
        Packet<?> otherPacket = that.getPacket();
        return packet == null ? otherPacket == null : packet.equals(otherPacket);
    }

    @Override
    public int hashCode() {
        int result = 1;
        Packet<?> packet = getPacket();
        result = result * 59 + (packet == null ? 43 : packet.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "PacketDispatchEvent(packet=" + getPacket() + ")";
    }
}
