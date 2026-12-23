package opentera.module.profile;

import java.io.IOException;
import java.util.function.BiConsumer;
import net.minecraft.util.EnumChatFormatting;
import opentera.command.ClientCommand;
import opentera.command.CommandContext;
import opentera.command.CommandException;
import opentera.command.PositionedArgument;
import opentera.game.chat.MessageLevel;

public class ProfileRemoveCommand extends ClientCommand {
    private final PositionedArgument<String> player = syntax.nextString("player", true);
    private final ProfileList profiles;
    private final BiConsumer<MessageLevel, String> output;

    public ProfileRemoveCommand(ProfileList profiles, BiConsumer<MessageLevel, String> output) {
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
        profiles.remove(profile);
        try {
            profiles.save();
        } catch (IOException failure) {
            throw new CommandException("Failed to save the " + profiles.getName() + " list", failure);
        }
        output.accept(MessageLevel.INFO, "Removed " + EnumChatFormatting.YELLOW + profile.getTabName()
                + EnumChatFormatting.RESET + " from the " + profiles.getName() + " list");
    }
}
