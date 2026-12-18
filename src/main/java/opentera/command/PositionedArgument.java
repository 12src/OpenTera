package opentera.command;

import java.util.function.Function;

public class PositionedArgument<T> {
    private final String name;
    private final boolean required;
    private final int index;
    private final Function<String, T> parser;

    public PositionedArgument(String name, boolean required, int index, Function<String, T> parser) {
        this.name = name;
        this.required = required;
        this.index = index;
        this.parser = parser;
    }

    public T get(CommandContext context) {
        if (index >= context.getArguments().size()) {
            if (!required) return null;
            throw new CommandException("Argument " + name + " is not provided");
        }
        try {
            return parser.apply(context.getArguments().get(index));
        } catch (NumberFormatException invalid) {
            throw new CommandException("Argument " + name + " is invalid");
        }
    }

    public String getName() {
        return name;
    }

    public boolean isRequired() {
        return required;
    }

    public int getIndex() {
        return index;
    }
}
