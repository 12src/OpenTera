package opentera.command.builtin;

import java.util.function.BiConsumer;
import net.minecraft.util.EnumChatFormatting;
import opentera.command.ClientCommand;
import opentera.command.CommandContext;
import opentera.command.PositionedArgument;
import opentera.config.BooleanOption;
import opentera.game.chat.MessageLevel;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.module.Modules;

public class ToggleCommand extends ClientCommand {
    private final PositionedArgument<String> name = syntax.nextString("module", true);
    private final BiConsumer<MessageLevel, String> output;

    public ToggleCommand(BiConsumer<MessageLevel, String> output) {
        this.output = output;
    }

    @Override
    public void run(CommandContext context) {
        String target = name.get(context);
        Module module = Modules.find(target);
        if (module == null) {
            output.accept(MessageLevel.ERROR, "Module " + EnumChatFormatting.YELLOW + target
                    + EnumChatFormatting.RESET + " does not exist");
            return;
        }
        BooleanOption enabled = ModuleToggle.enabled(module);
        enabled.set(!enabled.get());
        String status = enabled.get() ? EnumChatFormatting.GREEN + "enabled" : EnumChatFormatting.RED + "disabled";
        output.accept(MessageLevel.INFO, "Module " + EnumChatFormatting.YELLOW + module.getName()
                + EnumChatFormatting.RESET + " is now " + status);
    }
}
