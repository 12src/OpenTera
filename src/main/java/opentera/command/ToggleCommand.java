package opentera.command;

import java.util.function.BiConsumer;
import net.minecraft.util.EnumChatFormatting;
import opentera.config.BooleanOption;
import opentera.module.Module;
import opentera.util.MessageLevel;
import opentera.util.ModuleUtils;

public class ToggleCommand extends ClientCommand {
    private final PositionedArgument<String> name = syntax.nextString("module", true);
    private final BiConsumer<MessageLevel, String> output;

    public ToggleCommand(BiConsumer<MessageLevel, String> output) {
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
        BooleanOption enabled = ModuleUtils.enabled(module);
        enabled.set(!enabled.get());
        String status = enabled.get() ? EnumChatFormatting.GREEN + "enabled" : EnumChatFormatting.RED + "disabled";
        output.accept(MessageLevel.INFO, "Module " + EnumChatFormatting.YELLOW + module.getName()
                + EnumChatFormatting.RESET + " is now " + status);
    }
}
