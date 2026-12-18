package opentera.command;

import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.util.EnumChatFormatting;
import opentera.config.KeybindOption;
import opentera.module.Macro;
import opentera.module.Macros;
import opentera.util.MessageLevel;

public class MacroListCommand extends ClientCommand {
    private final Macros macros;
    private final BiConsumer<MessageLevel, String> output;

    public MacroListCommand(Macros macros, BiConsumer<MessageLevel, String> output) {
        this.macros = macros;
        this.output = output;
    }

    @Override
    public void run(CommandContext context) {
        List<Macro> entries = macros.getMacros();
        output.accept(MessageLevel.INFO, EnumChatFormatting.WHITE + "Macros "
                + EnumChatFormatting.GRAY + "(" + entries.size() + ")");
        for (Macro macro : entries) {
            String label = macro.getKeys().isEmpty() ? "unbound" : KeybindOption.format(macro.getKeys(), false);
            output.accept(MessageLevel.INFO, " " + EnumChatFormatting.YELLOW + label);
            for (String line : macro.getLines()) {
                output.accept(MessageLevel.INFO, "   " + EnumChatFormatting.GRAY + line);
            }
        }
    }
}
