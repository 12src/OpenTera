package opentera.command.builtin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import net.minecraft.util.EnumChatFormatting;
import opentera.command.ClientCommand;
import opentera.command.CommandContext;
import opentera.command.CommandException;
import opentera.command.CommandUtils;
import opentera.command.GreedyArgument;
import opentera.command.PositionedArgument;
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
import opentera.config.Option;
import opentera.config.PositionOption;
import opentera.config.StringOption;
import opentera.game.chat.MessageLevel;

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
        Option match = settings.getGroups().stream()
                .flatMap(group -> group.getOptions().stream())
                .filter(entry -> ConfigStore.toSnakeCase(entry.getName()).equals(key))
                .findFirst().orElse(null);
        if (match == null) {
            output.accept(MessageLevel.ERROR, "Option " + label + " does not exist");
            return;
        }
        String current = format(match);
        if (current == null) {
            output.accept(MessageLevel.ERROR, "Option " + label + " has no value to show or set");
            return;
        }
        List<String> words = value.get(context);
        if (words.isEmpty()) {
            output.accept(MessageLevel.INFO, label + " is " + current);
        } else {
            set(match, String.join(" ", words));
            output.accept(MessageLevel.INFO, label + " is now " + format(match));
        }
    }

    private void list(ModuleConfig settings, String target) {
        List<String> lines = new ArrayList<>();
        for (ModuleConfigGroup group : settings.getGroups()) {
            for (Option entry : group.getOptions()) {
                String current = format(entry);
                if (current != null) lines.add(" " + highlight(ConfigStore.toSnakeCase(entry.getName())) + " " + current);
            }
        }
        output.accept(MessageLevel.INFO, EnumChatFormatting.WHITE + target + EnumChatFormatting.GRAY
                + " (" + lines.size() + " options)");
        lines.forEach(line -> output.accept(MessageLevel.INFO, line));
    }

    private static String format(Option option) {
        switch (option.getType()) {
            case BOOLEAN:
                return String.valueOf(((BooleanOption) option).get());
            case COLOR:
                return ColorOption.toHex(((ColorOption) option).get());
            case DOUBLE:
                DoubleOption decimal = (DoubleOption) option;
                return decimal.format(decimal.get());
            case ENUM:
                return ConfigStore.toSnakeCase(((EnumOption) option).getSelected());
            case INT:
                IntOption integer = (IntOption) option;
                return integer.format(integer.get());
            case KEYBIND:
                KeybindOption binding = (KeybindOption) option;
                return binding.getKeys().isEmpty() ? "none" : binding.getText();
            case POSITION:
                return ((PositionOption) option).format();
            case STRING:
                return String.valueOf(((StringOption) option).get());
            default:
                return null;
        }
    }

    private static void set(Option option, String text) {
        switch (option.getType()) {
            case BOOLEAN:
                BooleanOption flag = (BooleanOption) option;
                if (text.equalsIgnoreCase("toggle")) flag.set(!flag.get());
                else if (text.equalsIgnoreCase("true") || text.equalsIgnoreCase("false")) flag.set(Boolean.parseBoolean(text));
                else throw invalid(text, "true, false or toggle");
                break;
            case COLOR:
                if (!text.matches("#?(?:[0-9a-fA-F]{6}|[0-9a-fA-F]{8})")) {
                    throw invalid(text, "a hex colour like #FF8800");
                }
                ColorOption color = (ColorOption) option;
                color.set(ColorOption.parseHex(text, color.getPreset()));
                break;
            case DOUBLE:
                ((DoubleOption) option).set(number(text));
                break;
            case ENUM:
                EnumOption choice = (EnumOption) option;
                List<String> names = choice.getValues().stream().map(ConfigStore::toSnakeCase).collect(Collectors.toList());
                int index = names.lastIndexOf(ConfigStore.toSnakeCase(text));
                if (index < 0) throw invalid(text, String.join(", ", names));
                choice.set(index);
                break;
            case INT:
                ((IntOption) option).set((int) Math.round(number(text)));
                break;
            case KEYBIND:
                ((KeybindOption) option).set(CommandUtils.parseKeys(text.toUpperCase(Locale.ROOT)));
                break;
            case POSITION:
                ((PositionOption) option).parse(text);
                break;
            case STRING:
                ((StringOption) option).set(text);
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
