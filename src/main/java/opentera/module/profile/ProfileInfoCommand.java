package opentera.module.profile;

import java.util.function.BiConsumer;
import net.minecraft.util.EnumChatFormatting;
import opentera.command.ClientCommand;
import opentera.command.CommandContext;
import opentera.command.PositionedArgument;
import opentera.game.chat.MessageLevel;

public class ProfileInfoCommand extends ClientCommand {
    private final PositionedArgument<String> player = syntax.nextString("player", true);
    private final ProfileList profiles;
    private final BiConsumer<MessageLevel, String> output;

    public ProfileInfoCommand(ProfileList profiles, BiConsumer<MessageLevel, String> output) {
        this.profiles = profiles;
        this.output = output;
    }

    @Override
    public void run(CommandContext context) {
        String name = player.get(context);
        PlayerProfile profile = profiles.find(name);
        if (profile == null) {
            output.accept(MessageLevel.ERROR, "Player " + EnumChatFormatting.YELLOW + name
                    + EnumChatFormatting.RESET + " is not in the " + profiles.getName() + " list");
            return;
        }
        output.accept(MessageLevel.INFO, EnumChatFormatting.WHITE + profile.getName());
        printField("UUID", profile.getUuid() == null ? null : profile.getUuid().toString());
        printField("Tab Name", profile.getTabName());
        printField("Reason", profile.getReason());
    }

    private void printField(String label, String value) {
        output.accept(MessageLevel.INFO, " " + EnumChatFormatting.GRAY + label + " "
                + EnumChatFormatting.RESET
                + (value == null ? EnumChatFormatting.DARK_GRAY + "none" : value));
    }
}
