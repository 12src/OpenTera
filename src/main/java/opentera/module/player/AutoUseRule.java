package opentera.module.player;

import java.util.function.IntPredicate;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import opentera.config.BooleanOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfigGroup;

final class AutoUseRule {
    private final String[] names;
    private final BooleanOption enabled;
    private final BooleanOption pull;
    private final IntOption health;
    private final IntOption maxStock;
    private final IntOption cooldown;
    IntPredicate smartUse = count -> false;
    boolean includeAbsorption = true;
    int lastUse = -401;

    AutoUseRule(ModuleConfigGroup group, String name, int hp, int stock, int ticks, String... names) {
        this.names = names;
        enabled = group.addBoolean("Use " + name, true, "Whether to use " + name + " on its own");
        pull = group.addBoolean("Pull " + name, true, "Whether to swap " + name
                + " up from your inventory to use it, putting back whatever it displaced");
        health = group.addInt(name + " Health", hp, 0, 60, " HP", "Health below which " + name + " is used");
        maxStock = stock == -1 ? null : group.addInt(name + " Max Stock", stock, 0, 64, "",
                "How many " + name + " you may hold before one is used no matter your health");
        cooldown = ticks == -1 ? null : group.addInt(name + " Cooldown", ticks, 1, 400, " t",
                "How long to wait before using " + name + " again");
    }

    boolean matches(ItemStack stack) {
        if (stack == null) return false;
        for (String name : names) if (name.equals(stack.getDisplayName())) return true;
        return false;
    }

    int find(EntityPlayer player, int tick) {
        if (!enabled.get() || tick - lastUse <= (cooldown == null ? 20 : cooldown.get())) return -1;
        int first = -1;
        int count = 0;
        for (int i = 0; i < (pull.get() ? 36 : 9); i++) {
            ItemStack stack = player.inventory.mainInventory[i];
            if (!matches(stack)) continue;
            if (first < 0) first = i;
            count += stack.stackSize;
        }
        if (first < 0) return -1;
        float hp = player.getHealth() + (includeAbsorption ? player.getAbsorptionAmount() : 0);
        if (maxStock != null && count > maxStock.get() || smartUse.test(count)) return first;
        return hp >= health.get() ? -1 : first;
    }
}
