package opentera.module.player;

import net.minecraft.network.Packet;
import net.minecraft.network.play.client.C02PacketUseEntity;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C09PacketHeldItemChange;
import net.minecraft.network.play.client.C0BPacketEntityAction;
import net.minecraft.network.play.client.C0DPacketCloseWindow;
import net.minecraft.network.play.client.C0EPacketClickWindow;
import net.minecraft.network.play.client.C16PacketClientStatus;

public enum PacketAction {
    ATTACK("attack"),
    CLICK("inventory click"),
    CLOSE_INVENTORY("inventory close"),
    DIG("dig"),
    DROP("drop"),
    INTERACT("interact"),
    LEAVE_BED("leave bed"),
    MOUNT_JUMP("mount jump"),
    OPEN_INVENTORY("inventory open"),
    PICK_UP("inventory pick up"),
    PLACE("place"),
    QUICK_MOVE("inventory shift click"),
    RELEASE("release"),
    SLOT("held item change"),
    SNEAK("sneak"),
    SPRINT("sprint"),
    USE("use");

    private final String label;

    PacketAction(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    static boolean isOpenInventory(Packet<?> packet) {
        return packet instanceof C16PacketClientStatus && ((C16PacketClientStatus) packet).getStatus()
                == C16PacketClientStatus.EnumState.OPEN_INVENTORY_ACHIEVEMENT;
    }

    static PacketAction from(Packet<?> packet) {
        if (packet instanceof C02PacketUseEntity) {
            return ((C02PacketUseEntity) packet).getAction() == C02PacketUseEntity.Action.ATTACK ? ATTACK : INTERACT;
        }
        if (packet instanceof C08PacketPlayerBlockPlacement) {
            return ((C08PacketPlayerBlockPlacement) packet).getPlacedBlockDirection() == 255 ? USE : PLACE;
        }
        if (packet instanceof C07PacketPlayerDigging) {
            switch (((C07PacketPlayerDigging) packet).getStatus()) {
                case START_DESTROY_BLOCK:
                case ABORT_DESTROY_BLOCK:
                case STOP_DESTROY_BLOCK: return DIG;
                case RELEASE_USE_ITEM: return RELEASE;
                case DROP_ITEM:
                case DROP_ALL_ITEMS: return DROP;
                default: return null;
            }
        }
        if (packet instanceof C09PacketHeldItemChange) return SLOT;
        if (packet instanceof C0BPacketEntityAction) {
            switch (((C0BPacketEntityAction) packet).getAction()) {
                case START_SNEAKING:
                case STOP_SNEAKING: return SNEAK;
                case START_SPRINTING:
                case STOP_SPRINTING: return SPRINT;
                case STOP_SLEEPING: return LEAVE_BED;
                case RIDING_JUMP: return MOUNT_JUMP;
                case OPEN_INVENTORY: return OPEN_INVENTORY;
                default: return null;
            }
        }
        if (packet instanceof C0DPacketCloseWindow) return CLOSE_INVENTORY;
        if (packet instanceof C0EPacketClickWindow) {
            switch (((C0EPacketClickWindow) packet).getMode()) {
                case 0:
                case 6: return PICK_UP;
                case 1: return QUICK_MOVE;
                default: return CLICK;
            }
        }
        return isOpenInventory(packet) ? OPEN_INVENTORY : null;
    }
}
