package opentera.module.pit.swap;

import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import opentera.config.BooleanOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.network.PacketReceiveEvent;
import opentera.game.chat.MessageLevel;
import opentera.game.chat.MessageUtils;
import opentera.game.pit.PitEnchantmentType;
import opentera.game.pit.PitMysticItem;
import opentera.game.pit.PitUtils;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public final class MysticSwap implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ItemSwap swaps;
    private final String name;
    private final PitEnchantmentType enchantment;
    private final int priority;
    private final String preference;
    private final Predicate<ItemStack> matches;
    private IntOption health;
    private IntOption restoreHealth;
    private BooleanOption prefer;
    private String menu;
    private boolean requested;
    private boolean available;
    private volatile boolean used;
    private volatile boolean died;
    private int graceTicks;
    private int nonce;
    private int lives;

    MysticSwap(ItemSwap swaps, String name, PitEnchantmentType enchantment, int priority, String preference) {
        this.swaps = swaps;
        this.name = name;
        this.enchantment = enchantment;
        this.priority = priority;
        this.preference = preference;
        matches = PitUtils.enchanted(enchantment);
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public Category getCategory() {
        return Category.PIT_SWAP;
    }

    @Override
    public String getDescription() {
        return "Wears pants with " + enchantment.getName() + " when your health runs low, and takes them off once it recovers";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        health = general.addInt("Health", 6, 1, 20, " HP", "Health below which the pants go on");
        restoreHealth = general.addInt("Restore Health", 12, 1, 20, " HP", "Health above which your own pants go back on");
        if (preference != null) {
            prefer = general.addBoolean(preference, false, "Whether these pants win when both modules want to swap at once");
        }
        ModuleToggle.register(config, false, 0, this::enable, this::disable);
    }

    public PitEnchantmentType getEnchantment() {
        return enchantment;
    }

    public boolean isAvailable() {
        return available;
    }

    public boolean isUsed() {
        return used;
    }

    private void enable() {
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, 1, event -> tick());
        EventBus.CLIENT.register(this, PacketReceiveEvent.class, event -> {
            if (isDeath(event)) died = true;
        });
    }

    static boolean isDeath(PacketReceiveEvent event) {
        if (!(event.getPacket() instanceof S02PacketChat)) return false;
        S02PacketChat chat = (S02PacketChat) event.getPacket();
        return chat.getType() != 2 && chat.getChatComponent().getFormattedText().startsWith("§c§lDEATH! §7by ");
    }

    private void disable() {
        EventBus.CLIENT.unregister(this);
        release();
        available = false;
        nonce = 0;
    }

    private void release() {
        if (!requested) return;
        requested = false;
        swaps.release(this);
    }

    private void updateMenu() {
        String previous = menu;
        Container container = mc.thePlayer.openContainer;
        menu = container instanceof ContainerChest
                ? ((ContainerChest) container).getLowerChestInventory().getDisplayName().getUnformattedText() : null;
        if ("Permanent upgrades".equals(menu) && "Choose a perk".equals(previous)
                && PitUtils.hasEnchantment(mc.thePlayer, enchantment)) {
            used = false;
        }
    }

    private void updateUsage() {
        ItemStack stack = mc.thePlayer.getEquipmentInSlot(enchantment.getItemType().getArmorSlot());
        int previousNonce = nonce;
        int previousLives = lives;
        nonce = PitMysticItem.getNonce(stack);
        lives = PitMysticItem.getLives(stack);
        if (died) {
            died = false;
            used = false;
            graceTicks = 20;
        }
        if (graceTicks > 0) {
            graceTicks--;
            return;
        }
        if (used || !PitUtils.hasEnchantment(mc.thePlayer, enchantment)) return;
        if (enchantment == PitEnchantmentType.P_ESCAPE_POD) {
            PotionEffect regeneration = mc.thePlayer.getActivePotionEffect(Potion.regeneration);
            if (regeneration == null || regeneration.getAmplifier() + 1 < 2 || regeneration.getDuration() < 400) return;
        } else if (nonce == 0 || nonce != previousNonce || lives >= previousLives) {
            return;
        }
        used = true;
        MessageUtils.send(MessageLevel.INFO, enchantment.getName() + " has been used");
    }

    private void tick() {
        if (mc.thePlayer == null || mc.theWorld == null) {
            release();
            menu = null;
            available = false;
            nonce = 0;
            return;
        }
        updateMenu();
        updateUsage();
        available = SwapItems.available(matches);
        if (used || !available) {
            release();
            return;
        }
        float current = mc.thePlayer.getHealth();
        if (requested) {
            if (current >= Math.max(health.get(), restoreHealth.get())) release();
            return;
        }
        if (mc.thePlayer.getActivePotionEffect(Potion.poison) != null || current >= health.get()) return;
        requested = true;
        swaps.request(this, prefer != null && prefer.get() ? priority + 2 : priority).target(-2, matches);
    }
}
