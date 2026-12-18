package opentera.ui;

import java.util.List;

final class PaletteGroup<T> {
    private final String name;
    private final List<T> rows;

    public PaletteGroup(String name, List<T> rows) {
        this.name = name;
        this.rows = rows;
    }

    String name() {
        return name;
    }

    List<T> rows() {
        return rows;
    }
}
