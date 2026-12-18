package opentera.module;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import opentera.config.KeybindOption;
import opentera.module.pit.ItemSwap;
import opentera.pit.PitMysticItem;

public final class ItemBind {
    private static final int RIGHT_CLICK = KeybindOption.parseKey("MOUSE2");
    private final List<Integer> keys;
    private final String name;
    private final int nonce;
    private final int maxLives;
    private final List<String> enchantments;
    private final int slot;
    private String keyText;
    private String shortKeyText;
    boolean held;

    public ItemBind(List<Integer> keys, String name, int nonce, int maxLives, List<String> enchantments, int slot) {
        this.keys = keys;
        this.name = name;
        this.nonce = nonce;
        this.maxLives = maxLives;
        this.enchantments = enchantments;
        this.slot = slot;
    }

    public static ItemBind fromStack(List<Integer> keys, ItemStack stack, int slot) {
        return new ItemBind(keys, stack.getDisplayName(), PitMysticItem.getNonce(stack),
                PitMysticItem.getMaxLives(stack), ItemSwap.enchantments(stack), slot);
    }

    public Predicate<ItemStack> identity() {
        return ItemSwap.identity(name, nonce, maxLives, enchantments);
    }

    private ItemStack findStack() {
        int index = ItemSwap.findSlot(identity());
        return index == -1 ? null : Minecraft.getMinecraft().thePlayer.inventory.mainInventory[index];
    }

    public String getDisplayName() {
        PitMysticItem mystic = PitMysticItem.fromItemStack(findStack());
        if (mystic == null) return name;
        String overview = mystic.getMysticOverview(true, true);
        return overview.isEmpty() ? name : overview;
    }

    public boolean allowsAutoSlot() {
        ItemStack stack = findStack();
        if (stack != null) return ItemSwap.armorSlot(stack) != 0;
        return slot == -1 || ItemSwap.isEquipped(identity());
    }

    public boolean isRightClick() {
        return keys.size() == 1 && keys.get(0) == RIGHT_CLICK;
    }

    public boolean usesRightClick(ItemStack stack) {
        return slot != -1 && isRightClick() && ItemSwap.armorSlot(stack) == 0;
    }

    public List<Integer> getKeys() {
        return keys;
    }

    public String getKeyText() {
        if (keyText == null) keyText = KeybindOption.format(keys, false);
        return keyText;
    }

    String getShortKeyText() {
        if (shortKeyText == null) shortKeyText = KeybindOption.format(keys, true);
        return shortKeyText;
    }

    public String getName() {
        return name;
    }

    public int getNonce() {
        return nonce;
    }

    public int getMaxLives() {
        return maxLives;
    }

    public List<String> getEnchantments() {
        return enchantments;
    }

    public int getSlot() {
        return slot;
    }
}
