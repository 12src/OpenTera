package opentera.command.builtin;

import java.io.IOException;
import java.nio.file.Files;
import java.util.function.BiConsumer;
import net.minecraft.util.EnumChatFormatting;
import opentera.command.ClientCommand;
import opentera.command.CommandContext;
import opentera.command.CommandException;
import opentera.command.CommandUtils;
import opentera.command.PositionedArgument;
import opentera.config.Config;
import opentera.config.ConfigStore;
import opentera.game.chat.MessageLevel;

public class ConfigLoadCommand extends ClientCommand {
    private final PositionedArgument<String> name = syntax.nextString("name", true);
    private final Config config;
    private final ConfigStore store;
    private final BiConsumer<MessageLevel, String> output;

    public ConfigLoadCommand(Config config, ConfigStore store, BiConsumer<MessageLevel, String> output) {
        this.config = config;
        this.store = store;
        this.output = output;
    }

    @Override
    public void run(CommandContext context) {
        String target = name.get(context);
        CommandUtils.validateConfigName(target);
        if (!Files.exists(ConfigStore.pathFor(target))) {
            output.accept(MessageLevel.ERROR, "Config " + EnumChatFormatting.YELLOW + target
                    + EnumChatFormatting.RESET + " does not exist");
            return;
        }
        try {
            store.load(config, target);
        } catch (IOException failure) {
            throw new CommandException("Failed to load config " + target, failure);
        }
        store.setActiveName(target);
        output.accept(MessageLevel.INFO, "Loaded config " + EnumChatFormatting.YELLOW + target);
    }
}
