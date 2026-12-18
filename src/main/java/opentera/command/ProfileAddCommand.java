package opentera.command;

import java.io.IOException;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.util.EnumChatFormatting;
import opentera.module.ProfileList;
import opentera.pit.PlayerProfile;
import opentera.util.HypixelUtils;
import opentera.util.MessageLevel;

public class ProfileAddCommand extends ClientCommand {
    private final PositionedArgument<String> player = syntax.nextString("player", true);
    private final GreedyArgument reason = syntax.nextGreedy("reason");
    private final ProfileList profiles;
    private final BiConsumer<MessageLevel, String> output;

    public ProfileAddCommand(ProfileList profiles, BiConsumer<MessageLevel, String> output) {
        this.profiles = profiles;
        this.output = output;
    }

    @Override
    public void run(CommandContext context) {
        String name = player.get(context);
        PlayerProfile existing = profiles.find(name);
        if (existing != null) {
            output.accept(MessageLevel.ERROR, "Player " + EnumChatFormatting.YELLOW
                    + existing.getTabName() + EnumChatFormatting.RESET + " is already in the "
                    + profiles.getName() + " list");
            return;
        }
        List<String> words = reason.get(context);
        String text = words.isEmpty() ? null : String.join(" ", words);
        PlayerProfile profile = HypixelUtils.profile(name).withReason(text);
        profiles.add(profile);
        try {
            profiles.save();
        } catch (IOException failure) {
            throw new CommandException("Failed to save the " + profiles.getName() + " list", failure);
        }
        output.accept(MessageLevel.INFO, "Added " + EnumChatFormatting.YELLOW + profile.getTabName()
                + EnumChatFormatting.RESET + " to the " + profiles.getName() + " list");
    }
}
