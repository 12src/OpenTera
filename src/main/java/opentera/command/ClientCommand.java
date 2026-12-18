package opentera.command;

public abstract class ClientCommand implements Command {
    protected final CommandSyntax syntax = new CommandSyntax();

    @Override
    public final CommandSyntax getSyntax() {
        return syntax;
    }

    @Override
    public abstract void run(CommandContext context) throws CommandException;
}
