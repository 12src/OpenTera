package opentera.module.profile;

import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.util.EnumChatFormatting;
import opentera.command.ClientCommand;
import opentera.command.CommandContext;
import opentera.game.HypixelUtils;
import opentera.game.chat.MessageLevel;

public class ProfileListCommand extends ClientCommand {
    private final ProfileList profiles;
    private final BiConsumer<MessageLevel, String> output;

    public ProfileListCommand(ProfileList profiles, BiConsumer<MessageLevel, String> output) {
        this.profiles = profiles;
        this.output = output;
    }

    @Override
    public void run(CommandContext context) {
        List<PlayerProfile> entries = profiles.getProfiles();
        output.accept(MessageLevel.INFO, EnumChatFormatting.WHITE + profiles.getName() + " "
                + EnumChatFormatting.GRAY + "(" + entries.size() + ")");
        for (PlayerProfile profile : entries) {
            String indicator = (isOnline(profile) ? EnumChatFormatting.GREEN : EnumChatFormatting.DARK_GRAY)
                    + "\u25cf";
            String reason = profile.getReason();
            String suffix = reason == null ? "" : EnumChatFormatting.GRAY + " - " + reason;
            output.accept(MessageLevel.INFO, " " + indicator + " " + EnumChatFormatting.RESET
                    + profile.getTabName() + suffix);
        }
    }

    private static boolean isOnline(PlayerProfile profile) {
        if (profile.getUuid() != null) {
            return HypixelUtils.playerInfo(profile.getUuid()) != null;
        }
        return HypixelUtils.playerInfo(profile.getName()) != null;
    }
}
