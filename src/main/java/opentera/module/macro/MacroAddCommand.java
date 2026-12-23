package opentera.module.macro;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import net.minecraft.util.EnumChatFormatting;
import opentera.command.ClientCommand;
import opentera.command.CommandContext;
import opentera.command.CommandException;
import opentera.command.CommandUtils;
import opentera.command.GreedyArgument;
import opentera.command.PositionedArgument;
import opentera.config.KeybindOption;
import opentera.game.chat.MessageLevel;

public class MacroAddCommand extends ClientCommand {
    private final PositionedArgument<String> key = syntax.nextString("key", true);
    private final GreedyArgument message = syntax.nextGreedy("message");
    private final Macros macros;
    private final BiConsumer<MessageLevel, String> output;

    public MacroAddCommand(Macros macros, BiConsumer<MessageLevel, String> output) {
        this.macros = macros;
        this.output = output;
    }

    @Override
    public void run(CommandContext context) {
        List<Integer> keys = CommandUtils.parseKeys(key.get(context).toUpperCase(Locale.ROOT));
        if (keys.isEmpty()) throw new CommandException("A macro has to be bound to a key");
        List<String> words = message.get(context);
        if (words.isEmpty()) throw new CommandException("Argument message is not provided");

        String line = String.join(" ", words);
        Macro macro = macros.find(keys);
        if (macro == null) {
            macro = new Macro(keys);
            macros.add(macro);
        }
        macro.getLines().add(line);
        try {
            macros.save();
        } catch (IOException failure) {
            throw new CommandException("Failed to save the macro list", failure);
        }
        output.accept(MessageLevel.INFO, "Added " + EnumChatFormatting.YELLOW + line + EnumChatFormatting.RESET
                + " to the macro on " + EnumChatFormatting.YELLOW + KeybindOption.format(keys, false));
    }
}
