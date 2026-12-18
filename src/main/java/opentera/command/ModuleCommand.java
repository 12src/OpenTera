package opentera.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import net.minecraft.util.EnumChatFormatting;
import opentera.config.BooleanOption;
import opentera.config.ColorOption;
import opentera.config.Config;
import opentera.config.ConfigStore;
import opentera.config.DoubleOption;
import opentera.config.EnumOption;
import opentera.config.IntOption;
import opentera.config.KeybindOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.config.OptionType;
import opentera.util.CommandUtils;
import opentera.util.MessageLevel;

public class ModuleCommand extends ClientCommand {
    private final PositionedArgument<String> module = syntax.nextString("module", true);
    private final PositionedArgument<String> option = syntax.nextString("option", false);
    private final GreedyArgument value = syntax.nextGreedy("value");
    private final Config config;
    private final BiConsumer<MessageLevel, String> output;

    public ModuleCommand(Config config, BiConsumer<MessageLevel, String> output) {
        this.config = config;
        this.output = output;
    }

    @Override
    public void run(CommandContext context) {
        String target = ConfigStore.toSnakeCase(module.get(context));
        ModuleConfig settings = config.getModules().stream()
                .filter(entry -> ConfigStore.toSnakeCase(entry.getName()).equals(target)).findAny().orElse(null);
        if (settings == null) {
            output.accept(MessageLevel.ERROR, "Module " + highlight(target) + " does not exist");
            return;
        }
        String argument = option.get(context);
        if (argument == null) {
            list(settings, target);
            return;
        }
        String key = ConfigStore.toSnakeCase(argument);
        String label = highlight(target + " " + key);
        for (ModuleConfigGroup group : settings.getGroups()) {
            String name = group.getTypes().keySet().stream()
                    .filter(candidate -> ConfigStore.toSnakeCase(candidate).equals(key)).findAny().orElse(null);
            if (name == null) continue;
            OptionType type = group.getTypes().get(name);
            String current = format(group, name, type);
            if (current == null) {
                output.accept(MessageLevel.ERROR, "Option " + label + " has no value to show or set");
                return;
            }
            List<String> words = value.get(context);
            if (words.isEmpty()) {
                output.accept(MessageLevel.INFO, label + " is " + current);
            } else {
                set(group, name, type, String.join(" ", words));
                output.accept(MessageLevel.INFO, label + " is now " + format(group, name, type));
            }
            return;
        }
        output.accept(MessageLevel.ERROR, "Option " + label + " does not exist");
    }

    private void list(ModuleConfig settings, String target) {
        List<String> lines = new ArrayList<>();
        for (ModuleConfigGroup group : settings.getGroups()) {
            group.getTypes().forEach((name, type) -> {
                String current = format(group, name, type);
                if (current != null) lines.add(" " + highlight(ConfigStore.toSnakeCase(name)) + " " + current);
            });
        }
        output.accept(MessageLevel.INFO, EnumChatFormatting.WHITE + target + EnumChatFormatting.GRAY
                + " (" + lines.size() + " options)");
        lines.forEach(line -> output.accept(MessageLevel.INFO, line));
    }

    private static String format(ModuleConfigGroup group, String name, OptionType type) {
        switch (type) {
            case BOOLEAN:
                return String.valueOf(group.getBoolean(name).get());
            case COLOR:
                return ColorOption.toHex(group.getColor(name).get());
            case DOUBLE:
                DoubleOption decimal = group.getDouble(name);
                return decimal.format(decimal.get());
            case ENUM:
                return ConfigStore.toSnakeCase(group.getEnum(name).getSelected());
            case INT:
                IntOption integer = group.getInt(name);
                return integer.format(integer.get());
            case KEYBIND:
                KeybindOption binding = group.getKeybind(name);
                return binding.getKeys().isEmpty() ? "none" : binding.getText();
            case POSITION:
                return group.getPosition(name).format();
            case STRING:
                return String.valueOf(group.getString(name).get());
            default:
                return null;
        }
    }

    private static void set(ModuleConfigGroup group, String name, OptionType type, String text) {
        switch (type) {
            case BOOLEAN:
                BooleanOption flag = group.getBoolean(name);
                if (text.equalsIgnoreCase("toggle")) flag.set(!flag.get());
                else if (text.equalsIgnoreCase("true") || text.equalsIgnoreCase("false")) flag.set(Boolean.parseBoolean(text));
                else throw invalid(text, "true, false or toggle");
                break;
            case COLOR:
                if (!text.matches("#?(?:[0-9a-fA-F]{6}|[0-9a-fA-F]{8})")) {
                    throw invalid(text, "a hex colour like #FF8800");
                }
                ColorOption color = group.getColor(name);
                color.set(ColorOption.parseHex(text, color.getPreset()));
                break;
            case DOUBLE:
                group.getDouble(name).set(number(text));
                break;
            case ENUM:
                EnumOption choice = group.getEnum(name);
                List<String> names = choice.getValues().stream().map(ConfigStore::toSnakeCase).collect(Collectors.toList());
                int index = names.lastIndexOf(ConfigStore.toSnakeCase(text));
                if (index < 0) throw invalid(text, String.join(", ", names));
                choice.set(index);
                break;
            case INT:
                group.getInt(name).set((int) Math.round(number(text)));
                break;
            case KEYBIND:
                group.getKeybind(name).set(CommandUtils.parseKeys(text.toUpperCase(Locale.ROOT)));
                break;
            case POSITION:
                group.getPosition(name).parse(text);
                break;
            case STRING:
                group.getString(name).set(text);
                break;
        }
    }

    private static double number(String text) {
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException failure) {
            throw invalid(text, "a number");
        }
    }

    private static String highlight(String text) {
        return EnumChatFormatting.YELLOW + text + EnumChatFormatting.RESET;
    }

    private static CommandException invalid(String text, String expected) {
        return new CommandException("Value " + highlight(text) + " must be " + expected);
    }
}
