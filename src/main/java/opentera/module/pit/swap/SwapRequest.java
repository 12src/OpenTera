package opentera.module.pit.swap;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.item.ItemStack;

final class SwapRequest {
    final Object owner;
    final int priority;
    final Map<Integer, Predicate<ItemStack>> targets = new HashMap<>();

    SwapRequest(Object owner, int priority) {
        this.owner = owner;
        this.priority = priority;
    }

    SwapRequest target(int slot, Predicate<ItemStack> matches) {
        targets.put(slot, matches);
        return this;
    }

    int getPriority() {
        return priority;
    }
}
