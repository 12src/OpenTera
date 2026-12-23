package opentera.module.pit.tracking;

import net.minecraft.network.play.server.S19PacketEntityStatus;

public class VenomHurt {
    private final S19PacketEntityStatus packet;
    private final int swing;

    public VenomHurt(S19PacketEntityStatus packet, int swing) {
        this.packet = packet;
        this.swing = swing;
    }

    public S19PacketEntityStatus getPacket() {
        return packet;
    }

    public int getSwing() {
        return swing;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof VenomHurt)) return false;
        VenomHurt that = (VenomHurt) other;
        if (!that.canEqual(this) || getSwing() != that.getSwing()) return false;
        S19PacketEntityStatus packet = getPacket();
        S19PacketEntityStatus otherPacket = that.getPacket();
        return packet == null ? otherPacket == null : packet.equals(otherPacket);
    }

    public boolean canEqual(Object other) {
        return other instanceof VenomHurt;
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + getSwing();
        S19PacketEntityStatus packet = getPacket();
        return result * 59 + (packet == null ? 43 : packet.hashCode());
    }

    @Override
    public String toString() {
        return "VenomTimer.Hurt(packet=" + getPacket()
                + ", swing=" + getSwing() + ")";
    }
}
