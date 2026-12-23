package opentera.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class EnumOption extends IntValueOption {
    private final List<String> values;

    public EnumOption(String name, int preset, List<String> values, String description) {
        super(OptionType.ENUM, name, preset, description);
        this.values = Collections.unmodifiableList(new ArrayList<>(values));
    }

    public String getSelected() {
        return values.get(get());
    }

    public List<String> getValues() {
        return values;
    }
}
