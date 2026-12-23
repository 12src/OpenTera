package opentera.module.pit.swap;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import net.minecraft.util.EnumChatFormatting;
import opentera.command.ClientCommand;
import opentera.command.CommandContext;
import opentera.command.CommandException;
import opentera.command.CommandUtils;
import opentera.command.PositionedArgument;
import opentera.game.chat.MessageLevel;

public class ItemRemoveCommand extends ClientCommand {
    private final PositionedArgument<String> key = syntax.nextString("key", true);
    private final MacroSwap swaps;
    private final BiConsumer<MessageLevel, String> output;

    public ItemRemoveCommand(MacroSwap swaps, BiConsumer<MessageLevel, String> output) {
        this.swaps = swaps;
        this.output = output;
    }

    @Override
    public void run(CommandContext context) {
        String normalized = key.get(context).toUpperCase(Locale.ROOT);
        List<Integer> keys = CommandUtils.parseKeys(normalized);
        if (!swaps.removeByKey(keys)) {
            output.accept(MessageLevel.ERROR, "No item is bound to "
                    + EnumChatFormatting.YELLOW + normalized);
            return;
        }
        try {
            swaps.save();
        } catch (IOException failure) {
            throw new CommandException("Failed to save the item bind list", failure);
        }
        output.accept(MessageLevel.INFO, "Removed every item bound to "
                + EnumChatFormatting.YELLOW + normalized);
    }
}
