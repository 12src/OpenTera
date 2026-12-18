package opentera.module.player;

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
}
