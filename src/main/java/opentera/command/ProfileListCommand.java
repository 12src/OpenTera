package opentera.command;

import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.util.EnumChatFormatting;
import opentera.module.ProfileList;
import opentera.pit.PlayerProfile;
import opentera.util.HypixelUtils;
import opentera.util.MessageLevel;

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
