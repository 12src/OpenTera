package opentera.event.network;

import net.minecraft.network.Packet;

public class PacketSendEvent {
    private final Packet<?> packet;
    private boolean cancelled;

    public PacketSendEvent(Packet<?> packet) {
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
        return other instanceof PacketSendEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof PacketSendEvent)) return false;
        PacketSendEvent that = (PacketSendEvent) other;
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
        return "PacketSendEvent(packet=" + getPacket() + ", cancelled=" + isCancelled() + ")";
    }
}
