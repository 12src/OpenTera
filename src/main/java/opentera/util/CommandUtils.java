package opentera.util;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import net.minecraft.util.EnumChatFormatting;
import opentera.command.CommandException;
import opentera.config.ConfigStore;
import opentera.config.KeybindOption;

public class CommandUtils {
    public static void validateConfigName(String name) {
        try {
            Path target = ConfigStore.pathFor(name);
            if (target.getFileName().toString().equals(name + ".json")) return;
        } catch (InvalidPathException invalid) {
            throw new CommandException("Invalid config name " + name, invalid);
        }
        throw new CommandException("Invalid config name " + name);
    }

    public static int parseKey(String input) {
        String name = input.toUpperCase(Locale.ROOT);
        int key = KeybindOption.parseKey(name);
        if (key == 0 && !name.equals("NONE")) {
            throw new CommandException("Key " + EnumChatFormatting.YELLOW + name
                    + EnumChatFormatting.RESET + " does not exist");
        }
        return key;
    }

    public static List<Integer> parseKeys(String input) {
        for (String part : input.split("\\+")) {
            String key = part.trim();
            if (!key.isEmpty()) parseKey(key);
        }
        return KeybindOption.parseKeys(input);
    }
}
