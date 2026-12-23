package opentera.command.builtin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.util.EnumChatFormatting;
import opentera.command.ClientCommand;
import opentera.command.CommandContext;
import opentera.command.CommandException;
import opentera.config.ConfigStore;
import opentera.game.chat.MessageLevel;

public class ConfigListCommand extends ClientCommand {
    private final ConfigStore store;
    private final BiConsumer<MessageLevel, String> output;

    public ConfigListCommand(ConfigStore store, BiConsumer<MessageLevel, String> output) {
        this.store = store;
        this.output = output;
    }

    @Override
    public void run(CommandContext context) {
        List<String> names;
        try (Stream<Path> files = Files.list(ConfigStore.DIRECTORY)) {
            names = files.map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(".json"))
                    .map(name -> name.substring(0, name.length() - ".json".length()))
                    .sorted()
                    .collect(Collectors.toList());
        } catch (NoSuchFileException missing) {
            names = Collections.emptyList();
        } catch (IOException failure) {
            throw new CommandException("Failed to list configs", failure);
        }

        output.accept(MessageLevel.INFO, EnumChatFormatting.WHITE + "Configs "
                + EnumChatFormatting.GRAY + "(" + names.size() + ")");
        for (String name : names) {
            EnumChatFormatting color = name.equals(store.getActiveName())
                    ? EnumChatFormatting.GREEN : EnumChatFormatting.DARK_GRAY;
            output.accept(MessageLevel.INFO, " " + color + "● " + EnumChatFormatting.RESET + name);
        }
    }
}
