package opentera.config;

public class IntOption extends IntValueOption {
    private final int min;
    private final int max;
    private final String unit;

    public IntOption(String name, int preset, int min, int max, String unit, String description) {
        super(OptionType.INT, name, preset, description);
        this.min = min;
        this.max = max;
        this.unit = unit;
    }

    @Override
    public void set(int requested) {
        super.set(Math.max(min, Math.min(max, requested)));
    }

    public String format(int value) {
        return value + unit;
    }

    public int getMin() {
        return min;
    }

    public int getMax() {
        return max;
    }

    public String getUnit() {
        return unit;
    }
}
