package opentera.command;

import java.util.List;

public class CommandContext {
    private final String path;
    private final List<String> arguments;

    public CommandContext(String path, List<String> arguments) {
        this.path = path;
        this.arguments = arguments;
    }

    public String getPath() {
        return path;
    }

    public List<String> getArguments() {
        return arguments;
    }
}
