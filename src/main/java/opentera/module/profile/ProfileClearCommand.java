package opentera.module.profile;

import java.io.IOException;
import java.util.function.BiConsumer;
import net.minecraft.util.EnumChatFormatting;
import opentera.command.ClientCommand;
import opentera.command.CommandContext;
import opentera.command.CommandException;
import opentera.game.chat.MessageLevel;

public class ProfileClearCommand extends ClientCommand {
    private final ProfileList profiles;
    private final BiConsumer<MessageLevel, String> output;

    public ProfileClearCommand(ProfileList profiles, BiConsumer<MessageLevel, String> output) {
        this.profiles = profiles;
        this.output = output;
    }

    @Override
    public void run(CommandContext context) {
        int removed = profiles.getProfiles().size();
        profiles.clear();
        try {
            profiles.save();
        } catch (IOException failure) {
            throw new CommandException("Failed to save the " + profiles.getName() + " list", failure);
        }
        output.accept(MessageLevel.INFO, "Removed " + EnumChatFormatting.YELLOW + removed
                + EnumChatFormatting.RESET + " player" + (removed == 1 ? "" : "s")
                + " from the " + profiles.getName() + " list");
    }
}
