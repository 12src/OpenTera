package opentera.ui;

import java.util.ArrayList;
import java.util.List;

final class MacroEditorEntry {
    private List<Integer> keys = new ArrayList<>();
    private final List<TeraTextField> lines = new ArrayList<>();

    List<Integer> keys() {
        return keys;
    }

    void setKeys(List<Integer> keys) {
        this.keys = keys;
    }

    List<TeraTextField> lines() {
        return lines;
    }
}
