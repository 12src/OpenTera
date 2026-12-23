package opentera.config;

public abstract class Option {
    private final OptionType type;
    private final String name;
    private final String description;

    Option(OptionType type, String name, String description) {
        this.type = type;
        this.name = name;
        this.description = description;
    }

    public final OptionType getType() {
        return type;
    }

    public final String getName() {
        return name;
    }

    public final String getDescription() {
        return description;
    }
}
