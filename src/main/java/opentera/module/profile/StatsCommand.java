package opentera.module.profile;

import java.util.function.BiConsumer;
import net.minecraft.util.EnumChatFormatting;
import opentera.command.ClientCommand;
import opentera.command.CommandContext;
import opentera.command.PositionedArgument;
import opentera.game.chat.MessageLevel;

public class StatsCommand extends ClientCommand {
    private final PositionedArgument<String> player = syntax.nextString("player", true);
    private final PlayerStats stats;
    private final BiConsumer<MessageLevel, String> output;

    public StatsCommand(PlayerStats stats, BiConsumer<MessageLevel, String> output) {
        this.stats = stats;
        this.output = output;
    }

    @Override
    public void run(CommandContext context) {
        String name = player.get(context);
        PlayerRecord record = stats.find(name);
        if (record == null) {
            output.accept(MessageLevel.ERROR, "No kills on or deaths to " + EnumChatFormatting.YELLOW + name);
            return;
        }
        double ratio = record.getDeaths() == 0 ? record.getKills() : (double) record.getKills() / record.getDeaths();
        output.accept(MessageLevel.INFO, EnumChatFormatting.WHITE + record.getName()
                + EnumChatFormatting.GRAY + " Kills " + EnumChatFormatting.GREEN + record.getKills()
                + EnumChatFormatting.GRAY + " Deaths " + EnumChatFormatting.RED + record.getDeaths()
                + EnumChatFormatting.GRAY + " KDR " + EnumChatFormatting.YELLOW + String.format("%.2f", ratio));
    }
}
