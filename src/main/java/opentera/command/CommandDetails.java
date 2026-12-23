package opentera.command;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class CommandDetails {
    private final String name;
    private final String description;
    private final List<String> aliases;
    private final Command command;

    public CommandDetails(String name, Command command, String description, String... aliases) {
        this.name = name.toLowerCase();
        this.description = description;
        this.aliases = Arrays.stream(aliases).map(String::toLowerCase).collect(Collectors.toList());
        this.command = command;
    }

    public List<String> getAliases() {
        return Collections.unmodifiableList(aliases);
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Command getCommand() {
        return command;
    }
}
