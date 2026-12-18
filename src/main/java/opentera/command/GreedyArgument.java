package opentera.command;

import java.util.Collections;
import java.util.List;

public class GreedyArgument {
    private final String name;
    private final int index;

    public GreedyArgument(String name, int index) {
        this.name = name;
        this.index = index;
    }

    public List<String> get(CommandContext context) {
        List<String> arguments = context.getArguments();
        return index >= arguments.size() ? Collections.emptyList() : arguments.subList(index, arguments.size());
    }

    public String getName() {
        return name;
    }

    public int getIndex() {
        return index;
    }
}
