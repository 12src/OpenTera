package opentera.event.network;

import net.minecraft.network.Packet;

public class PacketReceiveEvent {
    private final Packet<?> packet;
    private boolean cancelled;

    public PacketReceiveEvent(Packet<?> packet) {
        this.packet = packet;
    }

    public Packet<?> getPacket() {
        return packet;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public boolean canEqual(Object other) {
        return other instanceof PacketReceiveEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof PacketReceiveEvent)) return false;
        PacketReceiveEvent that = (PacketReceiveEvent) other;
        if (!that.canEqual(this) || isCancelled() != that.isCancelled()) return false;
        Packet<?> packet = getPacket();
        Packet<?> otherPacket = that.getPacket();
        return packet == null ? otherPacket == null : packet.equals(otherPacket);
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + (isCancelled() ? 79 : 97);
        Packet<?> packet = getPacket();
        result = result * 59 + (packet == null ? 43 : packet.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "PacketReceiveEvent(packet=" + getPacket() + ", cancelled=" + isCancelled() + ")";
    }
}
