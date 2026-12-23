package opentera.game.chat;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

public class MessageUtils {
    public static void send(MessageLevel level, String message) {
        String prefix = EnumChatFormatting.GRAY + "[" + level.getColor() + "T"
                + EnumChatFormatting.GRAY + "] " + EnumChatFormatting.RESET;
        Minecraft.getMinecraft().ingameGUI.getChatGUI().printChatMessage(new ChatComponentText(prefix + message));
    }
}
