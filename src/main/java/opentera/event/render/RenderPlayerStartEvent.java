package opentera.event.render;

import net.minecraft.client.entity.AbstractClientPlayer;

public class RenderPlayerStartEvent {
    private final AbstractClientPlayer player;

    public RenderPlayerStartEvent(AbstractClientPlayer player) {
        this.player = player;
    }

    public AbstractClientPlayer getPlayer() {
        return player;
    }

    public boolean canEqual(Object other) {
        return other instanceof RenderPlayerStartEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof RenderPlayerStartEvent)) return false;
        RenderPlayerStartEvent that = (RenderPlayerStartEvent) other;
        if (!that.canEqual(this)) return false;
        AbstractClientPlayer player = getPlayer();
        AbstractClientPlayer otherPlayer = that.getPlayer();
        return player == null ? otherPlayer == null : player.equals(otherPlayer);
    }

    @Override
    public int hashCode() {
        int result = 1;
        AbstractClientPlayer player = getPlayer();
        result = result * 59 + (player == null ? 43 : player.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "RenderPlayerStartEvent(player=" + getPlayer() + ")";
    }
}
