package opentera.module.pit.swap;

import java.util.Arrays;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import opentera.config.BooleanOption;
import opentera.config.EnumOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.network.PacketReceiveEvent;
import opentera.game.chat.MessageLevel;
import opentera.game.chat.MessageUtils;
import opentera.game.pit.PitEnchantmentType;
import opentera.game.pit.PitUtils;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public final class DarkSwap implements Module {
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
        ModuleToggle.register(config, false, 0, this::enable, this::disable);
    }

    private void enable() {
        died = false;
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, event -> tick());
        EventBus.CLIENT.register(this, PacketReceiveEvent.class, event -> {
            if (disableOnDeath.get() && MysticSwap.isDeath(event)) died = true;
        });
    }

    private void disable() {
        EventBus.CLIENT.unregister(this);
        swaps.release(this);
    }

    private Predicate<ItemStack> requestedWeapon() {
        return moveWeapon.get() ? SwapItems.weapon(preference.get() == 1) : null;
    }

    boolean wants(int slot) {
        if (slot == -2) return true;
        if (slot == -1) return moveBoots.get() && SwapItems.available(SwapItems.DIAMOND_BOOTS);
        return slot == weaponSlot.get() - 1 && requestedWeapon() != null;
    }

    public void relinquish(int slot) {
        BooleanOption enabled = ModuleToggle.enabled(this);
        if (enabled == null || !enabled.get() || !wants(slot)) return;
        enabled.set(false);
        MessageUtils.send(MessageLevel.WARNING, "DarkSwap: disabled, a swap wants a slot it uses");
    }

    private void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) return;
        if (died) {
            died = false;
            ModuleToggle.enabled(this).set(false);
        } else if (!request(this, 10)) {
            MessageUtils.send(MessageLevel.ERROR, "No pants with " + PitEnchantmentType.P_SOMBER.getName()
                    + " are in your inventory");
            ModuleToggle.enabled(this).set(false);
        }
    }

    boolean request(Object owner, int priority) {
        if (swaps.hasHigherPriority(-2, priority)) {
            swaps.release(owner);
            return true;
        }
        boolean misery = SwapItems.available(MISERY);
        if (!misery && !SwapItems.available(SOMBER)) return false;
        SwapRequest request = swaps.request(owner, priority).target(-2, misery ? MISERY : SOMBER);
        if (wants(-1)) request.target(-1, SwapItems.DIAMOND_BOOTS);
        Predicate<ItemStack> weapon = requestedWeapon();
        if (weapon != null) request.target(weaponSlot.get() - 1, weapon);
        return true;
    }
}
