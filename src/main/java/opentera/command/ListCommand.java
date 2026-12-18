package opentera.command;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import net.minecraft.util.EnumChatFormatting;
import opentera.config.KeybindOption;
import opentera.module.Module;
import opentera.util.MessageLevel;
import opentera.util.ModuleUtils;

public class ListCommand extends ClientCommand {
    private final BiConsumer<MessageLevel, String> output;

    public ListCommand(BiConsumer<MessageLevel, String> output) {
        this.output = output;
    }

    @Override
    public void run(CommandContext context) {
        List<Module> modules = ModuleUtils.modules().stream()
                .filter(module -> ModuleUtils.enabled(module) != null).collect(Collectors.toList());
        long count = modules.stream().filter(module -> ModuleUtils.enabled(module).get()).count();
        output.accept(MessageLevel.INFO, EnumChatFormatting.WHITE + "Modules " + EnumChatFormatting.GRAY + "("
                + EnumChatFormatting.GREEN + count + EnumChatFormatting.GRAY + "/" + modules.size() + " enabled)");
        for (Module module : modules) {
            EnumChatFormatting color = ModuleUtils.enabled(module).get() ? EnumChatFormatting.GREEN : EnumChatFormatting.RED;
            KeybindOption binding = ModuleUtils.keybind(module);
            String keys = binding.getKeys().isEmpty() ? "" : EnumChatFormatting.GRAY + " ["
                    + EnumChatFormatting.YELLOW + binding.getText() + EnumChatFormatting.GRAY + "]";
            output.accept(MessageLevel.INFO, " " + color + "● " + EnumChatFormatting.RESET + module.getName() + keys);
        }
    }
}
