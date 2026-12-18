package opentera.command;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

public class CommandSyntax {
    private final List<PositionedArgument<?>> arguments = new ArrayList<>();
    private GreedyArgument greedy;
    private int nextIndex;

    public List<PositionedArgument<?>> getArguments() {
        return Collections.unmodifiableList(arguments);
    }

    public GreedyArgument getGreedyArgument() {
        return greedy;
    }

    public GreedyArgument nextGreedy(String name) {
        checkGreedy();
        greedy = new GreedyArgument(name, nextIndex++);
        return greedy;
    }

    public PositionedArgument<Integer> nextInt(String name, boolean required) {
        return next(name, required, Integer::parseInt);
    }

    public PositionedArgument<String> nextString(String name, boolean required) {
        return next(name, required, value -> value);
    }

    private void checkGreedy() {
        if (greedy != null) {
            throw new IllegalStateException("Greedy argument is already defined");
        }
    }

    private <T> PositionedArgument<T> next(String name, boolean required, Function<String, T> parser) {
        checkGreedy();
        if (arguments.stream().anyMatch(argument -> !argument.isRequired())) {
            throw new IllegalStateException("Optional argument is already defined");
        }
        PositionedArgument<T> argument = new PositionedArgument<>(name, required, nextIndex++, parser);
        arguments.add(argument);
        return argument;
    }
}
