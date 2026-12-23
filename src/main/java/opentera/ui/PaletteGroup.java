package opentera.ui;

import java.util.List;

final class PaletteGroup {
    final String name;
    final List<OptionRow> rows;

    PaletteGroup(String name, List<OptionRow> rows) {
        this.name = name;
        this.rows = rows;
    }
}
