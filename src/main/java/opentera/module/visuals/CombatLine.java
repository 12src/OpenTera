package opentera.module.visuals;

import java.util.Objects;

public final class CombatLine {
    private final String label;
    private final String suffix;
    private final int suffixColor;
    private final String value;
    private final int color;
    private final String unit;
    private final int group;

    public CombatLine(String label, String suffix, int suffixColor, String value, int color, String unit, int group) {
        this.label = label;
        this.suffix = suffix;
        this.suffixColor = suffixColor;
        this.value = value;
        this.color = color;
        this.unit = unit;
        this.group = group;
    }

    public String getLabel() {
        return label;
    }

    public String getSuffix() {
        return suffix;
    }

    public int getSuffixColor() {
        return suffixColor;
    }

    public String getValue() {
        return value;
    }

    public int getColor() {
        return color;
    }

    public String getUnit() {
        return unit;
    }

    public int getGroup() {
        return group;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof CombatLine)) return false;
        CombatLine that = (CombatLine) other;
        return getSuffixColor() == that.getSuffixColor()
                && getColor() == that.getColor()
                && getGroup() == that.getGroup()
                && Objects.equals(getLabel(), that.getLabel())
                && Objects.equals(getSuffix(), that.getSuffix())
                && Objects.equals(getValue(), that.getValue())
                && Objects.equals(getUnit(), that.getUnit());
    }

    @Override
    public int hashCode() {
        int result = 1;
        result = result * 59 + getSuffixColor();
        result = result * 59 + getColor();
        result = result * 59 + getGroup();
        result = result * 59 + (getLabel() == null ? 43 : getLabel().hashCode());
        result = result * 59 + (getSuffix() == null ? 43 : getSuffix().hashCode());
        result = result * 59 + (getValue() == null ? 43 : getValue().hashCode());
        result = result * 59 + (getUnit() == null ? 43 : getUnit().hashCode());
        return result;
    }

    @Override
    public String toString() {
        return "CombatHud.Line(label=" + getLabel()
                + ", suffix=" + getSuffix()
                + ", suffixColor=" + getSuffixColor()
                + ", value=" + getValue()
                + ", color=" + getColor()
                + ", unit=" + getUnit()
                + ", group=" + getGroup() + ")";
    }
}
