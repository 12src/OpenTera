package opentera.command.builtin;

import java.awt.Desktop;
import java.io.File;
import java.nio.file.Files;
import java.util.function.BiConsumer;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.Util;
import opentera.command.ClientCommand;
import opentera.command.CommandContext;
import opentera.command.CommandException;
import opentera.config.ConfigStore;
import opentera.game.chat.MessageLevel;

public class ConfigFolderCommand extends ClientCommand {
    private final BiConsumer<MessageLevel, String> output;

    public ConfigFolderCommand(BiConsumer<MessageLevel, String> output) {
        this.output = output;
    }

    @Override
    public void run(CommandContext context) {
        File directory = ConfigStore.DIRECTORY.toAbsolutePath().toFile();
        try {
            Files.createDirectories(ConfigStore.DIRECTORY);
            if (Util.getOSType() == Util.EnumOS.OSX) {
                new ProcessBuilder("/usr/bin/open", directory.getPath()).start();
            } else {
                Desktop.getDesktop().open(directory);
            }
        } catch (Exception failure) {
            throw new CommandException("Failed to open " + directory.getPath(), failure);
        }
        output.accept(MessageLevel.INFO, "Opened " + EnumChatFormatting.YELLOW + directory.getPath());
    }
}
