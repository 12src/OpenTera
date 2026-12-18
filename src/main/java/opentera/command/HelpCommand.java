package opentera.command;

public class HelpCommand extends ClientCommand {
    private SubCommand parent;

    public void setParent(SubCommand parent) {
        this.parent = parent;
    }

    @Override
    public void run(CommandContext context) {
        String path = context.getPath();
        int separator = path.lastIndexOf(' ');
        parent.showHelp(separator < 0 ? "" : path.substring(0, separator));
    }
}
