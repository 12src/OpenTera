package opentera.event.network;

import java.util.Objects;

public class HandshakeEvent {
    private String ip;

    public HandshakeEvent(String ip) {
        this.ip = ip;
    }

    public String getIp() {
        return ip;
    }

    public void setIp(String ip) {
        this.ip = ip;
    }

    public boolean canEqual(Object other) {
        return other instanceof HandshakeEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof HandshakeEvent)) return false;
        HandshakeEvent that = (HandshakeEvent) other;
        return that.canEqual(this)
                && Objects.equals(getIp(), that.getIp());
    }

    @Override
    public int hashCode() {
        int result = 1;
        String ip = getIp();
        result = result * 59 + (ip == null ? 43 : ip.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "HandshakeEvent(ip=" + getIp() + ")";
    }
}
