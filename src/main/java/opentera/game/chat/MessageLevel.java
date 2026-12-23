package opentera.game.chat;

import net.minecraft.util.EnumChatFormatting;

public enum MessageLevel {
    INFO(EnumChatFormatting.BLUE),
    WARNING(EnumChatFormatting.YELLOW),
    ERROR(EnumChatFormatting.RED);

    private final EnumChatFormatting color;

    MessageLevel(EnumChatFormatting color) {
        this.color = color;
    }

    public EnumChatFormatting getColor() {
        return color;
    }
}
