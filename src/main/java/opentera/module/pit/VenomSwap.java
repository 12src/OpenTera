package opentera.module.pit;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import opentera.config.BooleanOption;
import opentera.config.EnumOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.ClientTickStartEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.pit.PitEnchantmentType;
import opentera.util.ModuleUtils;
import opentera.util.PitUtils;

public final class VenomSwap implements Module {
    private final ItemSwap swaps;
    private final DarkSwap dark;
    private BooleanOption bypassWithVenom;
    private BooleanOption moveWeapon;
    private EnumOption preference;
    private IntOption weaponSlot;
    private BooleanOption moveBedrock;
    private IntOption bedrockSlot;
    private static final Predicate<ItemStack> LEGGINGS = stack -> stack != null && stack.getItem() == Items.diamond_leggings;
    private static final Predicate<ItemStack> BOOTS = stack -> stack != null && stack.getItem() == Items.diamond_boots;
    private static final Predicate<ItemStack> BEDROCK = stack ->
            stack != null && stack.getItem() == Item.getItemFromBlock(Blocks.bedrock);
    private final Map<Integer, Predicate<ItemStack>> previous = new HashMap<>();
    private boolean active;
    private int firstSlot;
    private Predicate<ItemStack> firstTarget;

    public VenomSwap(ItemSwap swaps, DarkSwap dark) {
        this.swaps = swaps;
        this.dark = dark;
    }

    @Override
    public String getName() {
        return "VenomSwap";
    }

    @Override
    public Category getCategory() {
        return Category.PIT_SWAP;
    }

    @Override
    public String getDescription() {
        return "Wears diamond leggings and boots while Combo: Venom has you poisoned";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        bypassWithVenom = general.addBoolean("Bypass With Venom", false,
                "Whether to leave your own pants on while you are wearing Combo: Venom yourself");
        ModuleConfigGroup weapon = config.getOrCreateGroup("Weapon");
        moveWeapon = weapon.addBoolean("Move Weapon", true,
                "Whether to bring a weapon to the hotbar while poisoned");
        preference = weapon.addEnum("Preferred Weapon", 0, Arrays.asList("Spade", "Sword"),
                "Weapon brought first, an enchanted Diamond Sword over a plain one, falling back to the other if you have none");
        weaponSlot = weapon.addInt("Weapon Slot", 1, 1, 9, "",
                "Hotbar slot the weapon is brought to");
        ModuleConfigGroup bedrock = config.getOrCreateGroup("Bedrock");
        moveBedrock = bedrock.addBoolean("Move Bedrock", false,
                "Whether to bring Bedrock to the hotbar while poisoned");
        bedrockSlot = bedrock.addInt("Bedrock Slot", 2, 1, 9, "",
                "Hotbar slot the Bedrock is brought to");
        ModuleUtils.init(config, false, 0, this::enable, this::disable);
    }

    private void enable() {
        ModuleUtils.events().register(this, ClientTickStartEvent.class, event -> tick());
    }

    private void disable() {
        ModuleUtils.events().unregister(this);
        restore();
    }

    private void equip(int slot, Predicate<ItemStack> target) {
        if (target == null || previous.containsKey(slot) || !ItemSwap.available(target)
                || ItemSwap.inPlace(slot, target)) return;
        if (previous.isEmpty()) {
            firstSlot = slot;
            firstTarget = target;
        }
        dark.relinquish(slot);
        previous.put(slot, swaps.equip(slot, target));
    }

    private void restore() {
        if (!active) return;
        active = false;
        if (ItemSwap.inPlace(firstSlot, firstTarget)) previous.forEach(swaps::restore);
        previous.clear();
    }

    private void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) {
            active = false;
            previous.clear();
        } else if (mc.thePlayer.getActivePotionEffect(Potion.poison) == null || (bypassWithVenom.get()
                && PitUtils.hasEnchantment(mc.thePlayer, PitEnchantmentType.P_COMBO_VENOM))) {
            restore();
        } else if (!active) {
            equip(-2, LEGGINGS);
            equip(-1, BOOTS);
            if (moveWeapon.get()) equip(weaponSlot.get() - 1, ItemSwap.weapon(preference.get() == 1));
            if (moveBedrock.get()) equip(bedrockSlot.get() - 1, BEDROCK);
            active = !previous.isEmpty();
        }
    }
}
