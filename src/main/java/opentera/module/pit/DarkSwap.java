package opentera.module.pit;

import java.util.Arrays;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import opentera.config.BooleanOption;
import opentera.config.EnumOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.ClientTickStartEvent;
import opentera.event.PacketReceiveEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.pit.PitEnchantmentType;
import opentera.util.MessageLevel;
import opentera.util.MessageUtils;
import opentera.util.ModuleUtils;
import opentera.util.PitUtils;

public final class DarkSwap implements Module {
    private static final Predicate<ItemStack> BOOTS = stack -> stack != null && stack.getItem() == Items.diamond_boots;
    private static final Predicate<ItemStack> SOMBER = PitUtils.enchanted(PitEnchantmentType.P_SOMBER);
    private static final Predicate<ItemStack> MISERY = PitUtils.enchanted(PitEnchantmentType.P_MISERY);
    private final ItemSwap swaps;
    private BooleanOption disableOnDeath;
    private BooleanOption moveBoots;
    private BooleanOption moveWeapon;
    private EnumOption preference;
    private IntOption weaponSlot;
    private volatile boolean died;

    public DarkSwap(ItemSwap swaps) {
        this.swaps = swaps;
    }

    @Override
    public String getName() {
        return "DarkSwap";
    }

    @Override
    public Category getCategory() {
        return Category.PIT_SWAP;
    }

    @Override
    public String getDescription() {
        return "Wears your Misery pants with diamond boots and brings a weapon to the hotbar while it is on";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        disableOnDeath = general.addBoolean("Disable On Death", true,
                "Whether to turn the module off and put your own gear back on when you die");
        moveBoots = general.addBoolean("Move Diamond Boots", true, "Whether to put diamond boots on with the dark pants");
        ModuleConfigGroup weapon = config.getOrCreateGroup("Weapon");
        moveWeapon = weapon.addBoolean("Move Weapon", true, "Whether to bring a weapon to the hotbar");
        preference = weapon.addEnum("Preferred Weapon", 0, Arrays.asList("Spade", "Sword"),
                "Weapon brought first, an enchanted Diamond Sword over a plain one, falling back to the other if you have none");
        weaponSlot = weapon.addInt("Weapon Slot", 1, 1, 9, "", "Hotbar slot the weapon is brought to");
        ModuleUtils.init(config, false, 0, this::enable, this::disable);
    }

    private void enable() {
        died = false;
        ModuleUtils.events().register(this, ClientTickStartEvent.class, event -> tick());
        ModuleUtils.events().register(this, PacketReceiveEvent.class, event -> {
            if (disableOnDeath.get() && MysticSwap.isDeath(event)) died = true;
        });
    }

    private void disable() {
        ModuleUtils.events().unregister(this);
        swaps.release(this);
    }

    private Predicate<ItemStack> weapon() {
        return ItemSwap.weapon(preference.get() == 1);
    }

    boolean wants(int slot) {
        if (slot == -2) return true;
        if (slot == -1) return moveBoots.get() && ItemSwap.available(BOOTS);
        return moveWeapon.get() && slot == weaponSlot.get() - 1 && weapon() != null;
    }

    public void relinquish(int slot) {
        BooleanOption enabled = ModuleUtils.enabled(this);
        if (enabled == null || !enabled.get() || !wants(slot)) return;
        enabled.set(false);
        MessageUtils.send(MessageLevel.WARNING, "DarkSwap: disabled, a swap wants a slot it uses");
    }

    private void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) return;
        if (died) {
            died = false;
            ModuleUtils.enabled(this).set(false);
        } else if (!request(this, 10)) {
            MessageUtils.send(MessageLevel.ERROR, "No pants with " + PitEnchantmentType.P_SOMBER.getName()
                    + " are in your inventory");
            ModuleUtils.enabled(this).set(false);
        }
    }

    boolean request(Object owner, int priority) {
        if (swaps.hasHigherPriority(-2, priority)) {
            swaps.release(owner);
            return true;
        }
        boolean misery = ItemSwap.available(MISERY);
        if (!misery && !ItemSwap.available(SOMBER)) return false;
        SwapRequest request = swaps.request(owner, priority).target(-2, misery ? MISERY : SOMBER);
        int slot = weaponSlot.get() - 1;
        if (wants(-1)) request.target(-1, BOOTS);
        if (wants(slot)) request.target(slot, weapon());
        return true;
    }
}
