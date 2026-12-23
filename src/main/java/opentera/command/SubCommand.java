package opentera.command;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import net.minecraft.util.EnumChatFormatting;
import opentera.game.chat.MessageLevel;

public class SubCommand extends ClientCommand {
    private final List<CommandDetails> subCommands;
    private final PositionedArgument<String> name;
    private final GreedyArgument options;
    private final Supplier<String> prefix;
    private final BiConsumer<MessageLevel, String> output;

    public SubCommand(List<CommandDetails> subCommands, Supplier<String> prefix,
            BiConsumer<MessageLevel, String> output) {
        this.subCommands = subCommands;
        this.prefix = prefix;
        this.output = output;
        String names = subCommands.stream().map(CommandDetails::getName).collect(Collectors.joining("/"));
        name = syntax.nextString(names, true);
        options = syntax.nextGreedy("options");
    }

    @Override
    public void run(CommandContext context) {
        String path = context.getPath();
        if (context.getArguments().isEmpty()) {
            showHelp(path);
            return;
        }

        String token = name.get(context).toLowerCase();
        for (CommandDetails entry : subCommands) {
            if (entry.getName().equals(token) || entry.getAliases().contains(token)) {
                String childPath = path.isEmpty() ? token : path + " " + token;
                CommandContext child = new CommandContext(childPath, options.get(context));
                entry.getCommand().run(child);
                return;
            }
        }
        showHelp(path);
    }

    private static String usage(Command command) {
        CommandSyntax syntax = command.getSyntax();
        List<String> parts = new ArrayList<>();
        for (PositionedArgument<?> argument : syntax.getArguments()) {
            String name = argument.getName();
            parts.add(argument.isRequired() ? "<" + name + ">" : "[" + name + "]");
        }
        GreedyArgument greedy = syntax.getGreedyArgument();
        if (greedy != null) parts.add("[" + greedy.getName() + "...]");
        return String.join(" ", parts);
    }

    public void showHelp(String path) {
        String start = prefix.get() + (path.isEmpty() ? "" : path + " ");
        output.accept(MessageLevel.INFO, EnumChatFormatting.WHITE + "Commands "
                + EnumChatFormatting.GRAY + "(" + subCommands.size() + ")");
        for (CommandDetails entry : subCommands) {
            StringBuilder line = new StringBuilder(" ").append(EnumChatFormatting.YELLOW)
                    .append(start).append(entry.getName());
            String usage = usage(entry.getCommand());
            if (!usage.isEmpty()) line.append(EnumChatFormatting.RESET).append(" ").append(usage);
            if (!entry.getAliases().isEmpty()) {
                line.append(EnumChatFormatting.DARK_GRAY).append(" (")
                        .append(String.join(", ", entry.getAliases())).append(")");
            }
            String description = entry.getDescription();
            if (description != null && !description.isEmpty()) {
                line.append(EnumChatFormatting.GRAY).append(" - ").append(description);
            }
            output.accept(MessageLevel.INFO, line.toString());
        }
    }
}
