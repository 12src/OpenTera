package opentera.game.pit;

import net.minecraft.entity.EntityLiving;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

public enum PitItemType {
    SWORD("Sword", 0),
    BOW("Bow", 0),
    PANTS("Pants", 2),
    HELMET(EnumChatFormatting.GOLD + "Golden Helmet", 4),
    CHESTPLATE(EnumChatFormatting.AQUA + "Archangel Chestplate", 3),
    BOOTS(EnumChatFormatting.RED + "Armageddon Boots", 1);

    private final String displayName;
    private final int armorSlot;

    PitItemType(String displayName, int armorSlot) {
        this.displayName = displayName;
        this.armorSlot = armorSlot;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getArmorSlot() {
        return armorSlot;
    }

    public static PitItemType fromItem(Item item) {
        if (item == Items.golden_sword) return SWORD;
        if (item == Items.bow) return BOW;
        switch (EntityLiving.getArmorPosition(new ItemStack(item))) {
            case 1: return BOOTS;
            case 2: return PANTS;
            case 3: return CHESTPLATE;
            case 4: return HELMET;
            default: return null;
        }
    }
}
