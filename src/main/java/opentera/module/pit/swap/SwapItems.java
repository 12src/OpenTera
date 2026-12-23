package opentera.module.pit.swap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLiving;
import net.minecraft.init.Items;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import opentera.game.pit.PitEnchantment;
import opentera.game.pit.PitMysticItem;
import opentera.game.pit.PitUtils;

public final class SwapItems {
    static final Predicate<ItemStack> DIAMOND_BOOTS = stack -> stack != null && stack.getItem() == Items.diamond_boots;
    private static final Predicate<ItemStack> SPADE = PitUtils::isCombatSpade;
    private static final Predicate<ItemStack> SWORD = stack -> stack != null && stack.getItem() == Items.diamond_sword;
    private static final Predicate<ItemStack> ENCHANTED_SWORD = SWORD.and(ItemStack::isItemEnchanted);

    private SwapItems() {}

    static ItemStack stackAt(int slot) {
        Minecraft mc = Minecraft.getMinecraft();
        return slot < 0 ? mc.thePlayer.inventory.armorInventory[-slot - 1] : mc.thePlayer.inventory.mainInventory[slot];
    }

    static int armorSlot(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemArmor ? EntityLiving.getArmorPosition(stack) : 0;
    }

    static List<String> enchantments(ItemStack stack) {
        PitMysticItem mystic = PitMysticItem.fromItemStack(stack);
        if (mystic == null) return Collections.emptyList();
        List<String> names = new ArrayList<>();
        for (PitEnchantment enchantment : mystic.getEnchantments()) {
            names.add(enchantment.getType().getName() + " " + enchantment.getLevel());
        }
        Collections.sort(names);
        return names;
    }

    public static Predicate<ItemStack> identity(ItemStack stack) {
        if (stack == null) return item -> item == null;
        int nonce = PitMysticItem.getNonce(stack);
        return nonce == 0 ? identity(stack.getDisplayName(), 0, 0, null)
                : identity(stack.getDisplayName(), nonce, PitMysticItem.getMaxLives(stack), enchantments(stack));
    }

    static Predicate<ItemStack> identity(String name, int nonce, int maxLives, List<String> enchantments) {
        return item -> item != null && item.getDisplayName().equals(name)
                && PitMysticItem.getNonce(item) == nonce
                && (maxLives == 0 || PitMysticItem.getMaxLives(item) == maxLives)
                && (enchantments == null || enchantments.equals(enchantments(item)));
    }

    static int findSlot(Predicate<ItemStack> matches) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return -1;
        int best = -1;
        int count = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = mc.thePlayer.inventory.mainInventory[i];
            if (!matches.test(stack)) continue;
            int size = stack == null ? 0 : stack.stackSize;
            if (best == -1 || size > count) {
                best = i;
                count = size;
            }
        }
        return best;
    }

    static boolean isEquipped(Predicate<ItemStack> matches) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return false;
        for (ItemStack stack : mc.thePlayer.inventory.armorInventory) {
            if (stack != null && matches.test(stack)) return true;
        }
        return false;
    }

    static boolean inPlace(int slot, Predicate<ItemStack> matches) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return false;
        ItemStack stack = stackAt(slot);
        if (!matches.test(stack)) return false;
        if (stack == null || stack.stackSize >= stack.getMaxStackSize()) return true;
        int best = findSlot(matches);
        return best == -1 || mc.thePlayer.inventory.mainInventory[best].stackSize <= stack.stackSize;
    }

    static boolean available(Predicate<ItemStack> matches) {
        return findSlot(matches) != -1 || isEquipped(matches);
    }

    static Predicate<ItemStack> weapon(boolean preferSword) {
        if (!preferSword && available(SPADE)) return SPADE;
        if (available(ENCHANTED_SWORD)) return ENCHANTED_SWORD;
        if (available(SWORD)) return SWORD;
        return preferSword && available(SPADE) ? SPADE : null;
    }
}
