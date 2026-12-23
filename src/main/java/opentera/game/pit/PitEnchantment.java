package opentera.game.pit;

public class PitEnchantment {
    private final PitEnchantmentType type;
    private final int level;

    public PitEnchantment(PitEnchantmentType type, int level) {
        this.type = type;
        this.level = level;
    }

    public PitEnchantmentType getType() {
        return type;
    }

    public int getLevel() {
        return level;
    }

    public int getPriority() {
        int priority = 0;
        if (type == PitEnchantmentType.P_REGULARITY) priority += 30000;
        if (type == PitEnchantmentType.P_DO_IT_LIKE_THE_FRENCH) priority += 20000;
        if (type == PitEnchantmentType.P_HEIGH_HO) priority += 10000;
        if (type.isRare()) priority += 1000;
        if (type.isStrong()) priority += 100;
        return priority + level * 10 + type.getShortName().length();
    }

    public boolean canEqual(Object other) {
        return other instanceof PitEnchantment;
    }

    @Override
    public boolean equals(Object other) {
        if (other == this) return true;
        if (!(other instanceof PitEnchantment)) return false;
        PitEnchantment that = (PitEnchantment) other;
        return that.canEqual(this) && getLevel() == that.getLevel() && getType() == that.getType();
    }

    @Override
    public int hashCode() {
        int result = 59 + getLevel();
        PitEnchantmentType type = getType();
        return result * 59 + (type == null ? 43 : type.hashCode());
    }

    @Override
    public String toString() {
        return "PitEnchantment(type=" + getType() + ", level=" + getLevel() + ")";
    }
}
