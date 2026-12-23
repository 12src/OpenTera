package opentera.module.macro;

import java.util.ArrayList;
import java.util.List;

public final class Macro {
    private final List<Integer> keys;
    private final List<String> lines = new ArrayList<>();
    boolean held;

    public Macro(List<Integer> keys) {
        this.keys = keys;
    }

    public List<Integer> getKeys() {
        return keys;
    }

    public List<String> getLines() {
        return lines;
    }
}
