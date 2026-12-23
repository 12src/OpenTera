package opentera.module.macro;

import java.io.IOException;
import java.util.Locale;
import java.util.function.BiConsumer;
import net.minecraft.util.EnumChatFormatting;
import opentera.command.ClientCommand;
import opentera.command.CommandContext;
import opentera.command.CommandException;
import opentera.command.CommandUtils;
import opentera.command.PositionedArgument;
import opentera.game.chat.MessageLevel;

public class MacroRemoveCommand extends ClientCommand {
    private final PositionedArgument<String> key = syntax.nextString("key", true);
    private final Macros macros;
    private final BiConsumer<MessageLevel, String> output;

    public MacroRemoveCommand(Macros macros, BiConsumer<MessageLevel, String> output) {
        this.macros = macros;
        this.output = output;
    }

    @Override
    public void run(CommandContext context) {
        String name = key.get(context).toUpperCase(Locale.ROOT);
        Macro macro = macros.find(CommandUtils.parseKeys(name));
        if (macro == null) {
            output.accept(MessageLevel.ERROR, "No macro is bound to " + EnumChatFormatting.YELLOW + name);
            return;
        }
        macros.remove(macro);
        try {
            macros.save();
        } catch (IOException failure) {
            throw new CommandException("Failed to save the macro list", failure);
        }
        output.accept(MessageLevel.INFO, "Removed the macro on " + EnumChatFormatting.YELLOW + name);
    }
}
