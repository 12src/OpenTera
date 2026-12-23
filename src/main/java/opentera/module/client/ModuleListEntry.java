package opentera.module.client;

final class ModuleListEntry {
    private final String name;
    private final String suffix;
    private final float width;

    public ModuleListEntry(String name, String suffix, float width) {
        this.name = name;
        this.suffix = suffix;
        this.width = width;
    }

    String name() {
        return name;
    }

    String suffix() {
        return suffix;
    }

    float width() {
        return width;
    }
}
