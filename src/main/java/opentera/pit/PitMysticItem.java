package opentera.pit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumChatFormatting;
import opentera.util.HypixelUtils;

public class PitMysticItem {
    private static final Pattern ENCHANTMENT = Pattern.compile("^(?:§9|§dRARE! §9)(.+?) ?(I{0,3})?$");
    private static final Pattern LIVES = Pattern.compile("^§7Lives: §.(\\d+)§7/(\\d+)(?: §a♦)?$");
    public static final String SEPARATOR = EnumChatFormatting.WHITE + " / ";
    public static final String COMPACT_SEPARATOR = EnumChatFormatting.WHITE + "/";
    private static final Map<ItemStack, PitMysticItem> CACHE = Collections.synchronizedMap(new WeakHashMap<>());

    private final String displayName;
    private final PitItemType type;
    private final int tier;
    private final List<PitEnchantment> enchantments;
    private final int nonce;

    public PitMysticItem(String displayName, PitItemType type, int tier, List<PitEnchantment> enchantments, int nonce) {
        this.displayName = displayName;
        this.type = type;
        this.tier = tier;
        this.enchantments = enchantments;
        this.nonce = nonce;
    }

    public static PitMysticItem fromItemStack(ItemStack stack) {
        if (stack == null || !stack.hasTagCompound()) return null;
        NBTTagCompound tag = stack.getTagCompound();
        int nonce = tag.getCompoundTag("ExtraAttributes").getInteger("Nonce");
        if (nonce == 0 && HypixelUtils.isInPit()) return null;
        return CACHE.computeIfAbsent(stack, item -> parse(item, tag, nonce));
    }

    private static PitMysticItem parse(ItemStack stack, NBTTagCompound tag, int nonce) {
        PitItemType type = PitItemType.fromItem(stack.getItem());
        String name = EnumChatFormatting.getTextWithoutFormattingCodes(stack.getDisplayName());
        int tier = name.contains("Tier III") ? 3 : name.contains("Tier II") ? 2 : name.contains("Tier I") ? 1 : 0;
        List<PitEnchantment> enchantments = new ArrayList<>();
        NBTTagList lore = tag.getCompoundTag("display").getTagList("Lore", 8);
        for (int i = 0; i < lore.tagCount(); i++) {
            Matcher match = ENCHANTMENT.matcher(lore.getStringTagAt(i));
            if (!match.find()) continue;
            PitEnchantmentType enchantment = PitEnchantmentType.find(match.group(1), type);
            if (enchantment != null) {
                enchantments.add(new PitEnchantment(enchantment, Math.max(match.group(2).length(), 1)));
            }
        }
        return new PitMysticItem(stack.getDisplayName(), type, tier, Collections.unmodifiableList(enchantments), nonce);
    }

    public static int getNonce(ItemStack stack) {
        if (stack == null || !stack.hasTagCompound()) return 0;
        return stack.getTagCompound().getCompoundTag("ExtraAttributes").getInteger("Nonce");
    }

    public static int getLives(ItemStack stack) {
        return readLives(stack, 1);
    }

    public static int getMaxLives(ItemStack stack) {
        return readLives(stack, 2);
    }

    private static int readLives(ItemStack stack, int group) {
        if (stack == null || !stack.hasTagCompound()) return 0;
        NBTTagList lore = stack.getTagCompound().getCompoundTag("display").getTagList("Lore", 8);
        for (int i = 0; i < lore.tagCount(); i++) {
            Matcher match = LIVES.matcher(lore.getStringTagAt(i));
            if (match.find()) return Integer.parseInt(match.group(group));
        }
        return 0;
    }

    public boolean hasEnchantment(PitEnchantmentType type) {
        return enchantments.stream().anyMatch(enchantment -> enchantment.getType() == type);
    }

    public int getEnchantmentLevel(PitEnchantmentType type) {
        for (PitEnchantment enchantment : enchantments) {
            if (enchantment.getType() == type) return enchantment.getLevel();
        }
        return 0;
    }

    public int getTotalLevel() {
        return enchantments.stream().mapToInt(PitEnchantment::getLevel).sum();
    }

    public String getMysticOverview(boolean showWeak, boolean showLevels) {
        return getMysticOverview(showWeak, showLevels, SEPARATOR);
    }

    public String getMysticOverview(boolean showWeak, boolean showLevels, String separator) {
        return getEnchantments().stream()
                .filter(e -> e.getType().isStrong() || showWeak)
                .filter(e -> tier == 1 || e.getType() != PitEnchantmentType.P_SOMBER)
                .sorted(Comparator.comparingInt(PitEnchantment::getPriority).reversed())
                .map(e -> "" + e.getType().getColor() + EnumChatFormatting.BOLD + e.getType().getShortName()
                        + (showLevels ? " " + e.getLevel() : ""))
                .collect(Collectors.joining(separator));
    }

    public String getDisplayName() {
        return displayName;
    }

    public PitItemType getType() {
        return type;
    }

    public int getTier() {
        return tier;
    }

    public List<PitEnchantment> getEnchantments() {
        return enchantments;
    }

    public int getNonce() {
        return nonce;
    }

    public boolean canEqual(Object other) {
        return other instanceof PitMysticItem;
    }

    @Override
    public boolean equals(Object other) {
        if (other == this) return true;
        if (!(other instanceof PitMysticItem)) return false;
        PitMysticItem that = (PitMysticItem) other;
        return that.canEqual(this) && getTier() == that.getTier() && getNonce() == that.getNonce()
                && Objects.equals(getDisplayName(), that.getDisplayName()) && getType() == that.getType()
                && Objects.equals(getEnchantments(), that.getEnchantments());
    }

    @Override
    public int hashCode() {
        int result = 59 + getTier();
        result = result * 59 + getNonce();
        result = result * 59 + (getDisplayName() == null ? 43 : getDisplayName().hashCode());
        result = result * 59 + (getType() == null ? 43 : getType().hashCode());
        return result * 59 + (getEnchantments() == null ? 43 : getEnchantments().hashCode());
    }

    @Override
    public String toString() {
        return "PitMysticItem(displayName=" + getDisplayName() + ", type=" + getType()
                + ", tier=" + getTier() + ", enchantments=" + getEnchantments() + ", nonce=" + getNonce() + ")";
    }
}
