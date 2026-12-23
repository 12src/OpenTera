package opentera.module.pit.swap;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

final class SwapPlan {
    private final Deque<SwapClick> clicks = new ArrayDeque<>();
    private int source;
    private Predicate<ItemStack> expected;
    private String message;

    static int containerSlot(int index) {
        return index < 9 ? index + 36 : index;
    }

    void prepare(int source, int target, Predicate<ItemStack> expected, boolean restoring, IntSupplier workspace) {
        this.source = source;
        this.expected = expected;
        if (target >= 0) {
            clicks.add(new SwapClick(containerSlot(source), target));
        } else if (source < 9) {
            clicks.add(new SwapClick(9 + target, source));
        } else {
            int hotbar = workspace.getAsInt();
            clicks.add(new SwapClick(containerSlot(source), hotbar));
            clicks.add(new SwapClick(9 + target, hotbar));
            clicks.add(new SwapClick(containerSlot(source), hotbar));
        }
        ItemStack stack = SwapItems.stackAt(source);
        if (stack != null && !restoring) {
            message = stack.getDisplayName() + EnumChatFormatting.RESET + " has been equipped";
        }
    }

    boolean hasClicks() {
        return !clicks.isEmpty();
    }

    SwapClick next() {
        // Only the first click reads the original source. Later clicks move the displaced stack back.
        if (expected != null && !expected.test(SwapItems.stackAt(source))) {
            clear();
            return null;
        }
        expected = null;
        return clicks.removeFirst();
    }

    String message() {
        return message;
    }

    void clear() {
        clicks.clear();
        message = null;
        expected = null;
    }
}
