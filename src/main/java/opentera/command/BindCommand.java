package opentera.command;

import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import net.minecraft.util.EnumChatFormatting;
import opentera.config.KeybindOption;
import opentera.module.Module;
import opentera.util.CommandUtils;
import opentera.util.MessageLevel;
import opentera.util.ModuleUtils;

public class BindCommand extends ClientCommand {
    private final PositionedArgument<String> name = syntax.nextString("module", true);
    private final PositionedArgument<String> key = syntax.nextString("key", true);
    private final BiConsumer<MessageLevel, String> output;

    public BindCommand(BiConsumer<MessageLevel, String> output) {
        this.output = output;
    }

    @Override
    public void run(CommandContext context) {
        String target = name.get(context);
        Module module = ModuleUtils.find(target);
        if (module == null) {
            output.accept(MessageLevel.ERROR, "Module " + EnumChatFormatting.YELLOW + target
                    + EnumChatFormatting.RESET + " does not exist");
            return;
        }
        List<Integer> keys = CommandUtils.parseKeys(key.get(context).toUpperCase(Locale.ROOT));
        KeybindOption binding = ModuleUtils.keybind(module);
        binding.set(keys);
        String label = "Module " + EnumChatFormatting.YELLOW + module.getName() + EnumChatFormatting.RESET;
        output.accept(MessageLevel.INFO, label + (keys.isEmpty() ? " is now unbound"
                : " is now bound to " + EnumChatFormatting.YELLOW + binding.getText()));
    }
}
