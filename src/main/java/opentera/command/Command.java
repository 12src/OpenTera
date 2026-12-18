package opentera.command;

public interface Command {
    CommandSyntax getSyntax();

    void run(CommandContext context) throws CommandException;
}
