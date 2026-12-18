package opentera.module.pit;

import java.util.Objects;
import net.minecraft.entity.Entity;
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
        return that.canEqual(this)
                && getSwing() == that.getSwing()
                && Objects.equals(getPacket(), that.getPacket());
    }

    public boolean canEqual(Object other) {
        return other instanceof VenomHurt;
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + getSwing();
        result = result * 59 + (getPacket() == null ? 43 : getPacket().hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "VenomTimer.Hurt(packet=" + getPacket()
                + ", swing=" + getSwing() + ")";
    }
}
