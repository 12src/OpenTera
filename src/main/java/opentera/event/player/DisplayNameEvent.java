package opentera.event.player;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.IChatComponent;

public class DisplayNameEvent {
    private final EntityPlayer player;
    private IChatComponent name;

    public DisplayNameEvent(EntityPlayer player, IChatComponent name) {
        this.player = player;
        this.name = name;
    }

    public EntityPlayer getPlayer() {
        return player;
    }

    public IChatComponent getName() {
        return name;
    }

    public void setName(IChatComponent name) {
        this.name = name;
    }

    public boolean canEqual(Object other) {
        return other instanceof DisplayNameEvent;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof DisplayNameEvent)) return false;
        DisplayNameEvent that = (DisplayNameEvent) other;
        if (!that.canEqual(this)) return false;
        EntityPlayer player = getPlayer();
        EntityPlayer otherPlayer = that.getPlayer();
        if (player == null ? otherPlayer != null : !player.equals(otherPlayer)) return false;
        IChatComponent name = getName();
        IChatComponent otherName = that.getName();
        return name == null ? otherName == null : name.equals(otherName);
    }

    @Override
    public int hashCode() {
        int result = 1;
        EntityPlayer player = getPlayer();
        result = result * 59 + (player == null ? 43 : player.hashCode());
        IChatComponent name = getName();
        result = result * 59 + (name == null ? 43 : name.hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "DisplayNameEvent(player=" + getPlayer() + ", name=" + getName() + ")";
    }
}
