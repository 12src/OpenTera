package opentera.command;

import java.io.IOException;
import java.util.function.BiConsumer;
import net.minecraft.util.EnumChatFormatting;
import opentera.config.Config;
import opentera.config.ConfigStore;
import opentera.util.CommandUtils;
import opentera.util.MessageLevel;

public class ConfigSaveCommand extends ClientCommand {
    private final PositionedArgument<String> name = syntax.nextString("name", false);
    private final Config config;
    private final ConfigStore store;
    private final BiConsumer<MessageLevel, String> output;

    public ConfigSaveCommand(Config config, ConfigStore store, BiConsumer<MessageLevel, String> output) {
        this.config = config;
        this.store = store;
        this.output = output;
    }

    @Override
    public void run(CommandContext context) {
        String target = name.get(context);
        if (target == null) target = store.getActiveName();
        CommandUtils.validateConfigName(target);
        try {
            store.save(config, target);
        } catch (IOException failure) {
            throw new CommandException("Failed to save config " + target, failure);
        }
        store.setActiveName(target);
        output.accept(MessageLevel.INFO, "Saved config " + EnumChatFormatting.YELLOW + target);
    }
}
