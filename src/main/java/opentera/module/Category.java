package opentera.module;

import java.util.Objects;

public class Category {
    public static final Category COMBAT = new Category("Combat", -41620, 0);
    public static final Category PLAYER = new Category("Player", -19894, 10);
    public static final Category VISUALS = new Category("Visuals", -5211137, 20);
    public static final Category PIT = new Category("Pit", -12723068, 30);
    public static final Category PIT_SWAP = new Category("Pit (Swap)", -11884289, 35);
    public static final Category CLIENT = new Category("Client", -6642766, 40);

    private final String name;
    private final int color;
    private final int order;

    public Category(String name, int color, int order) {
        this.name = name;
        this.color = color;
        this.order = order;
    }

    public String getName() {
        return name;
    }

    public int getColor() {
        return color;
    }

    public int getOrder() {
        return order;
    }

    public boolean canEqual(Object other) {
        return other instanceof Category;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof Category)) return false;
        Category that = (Category) other;
        return that.canEqual(this) && getColor() == that.getColor() && getOrder() == that.getOrder()
                && Objects.equals(getName(), that.getName());
    }

    @Override
    public int hashCode() {
        int result = 59 + getColor();
        result = result * 59 + getOrder();
        String name = getName();
        return result * 59 + (name == null ? 43 : name.hashCode());
    }

    @Override
    public String toString() {
        return "Category(name=" + getName() + ", color=" + getColor() + ", order=" + getOrder() + ")";
    }
}
