package opentera.module.player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.EnumChatFormatting;
import opentera.config.BooleanOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.input.InputUpdateEndEvent;
import opentera.game.HypixelUtils;
import opentera.game.pit.PitUtils;
import opentera.mixin.AccessorKeyBinding;
import opentera.mixin.AccessorPlayerControllerMP;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.module.pit.swap.ItemSwap;

public final class AutoUse implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ItemSwap items;
    private final PacketOrder order;
    private IntOption pullBackDelay;
    private static final Pattern STREAK = Pattern.compile("Streak: (\\d{1,6})");
    private final List<AutoUseRule> rules = new ArrayList<>();
    private int tick;
    private boolean usedThisTick;
    private int originalSlot = -1;
    private int workspace;
    private int remaining;
    private AutoUseRule pulled;
    private Predicate<ItemStack> displaced;

    public AutoUse(ItemSwap items, PacketOrder order) {
        this.items = items;
        this.order = order;
    }

    @Override
    public String getName() {
        return "AutoUse";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Swaps to a Pit consumable, uses it and swaps back when your health or stock calls for it";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        pullBackDelay = general.addInt("Pull Back Delay", 5, 0, 20, " t",
                "How long a consumable pulled up from your inventory stays in the hotbar once it is no longer called for");
        rule(config, "Golden Head", 10, 5, 20, "§6Golden Head", "§6Golden Head ");
        rule(config, "Soup", 10, 7, 1, "§aTasty Soup", "§aAssist Soup");
        AutoUseRule potato = rule(config, "Rage Potato", 20, 5, 20, "§cRage Potato");
        BooleanOption resistance = config.getOrCreateGroup("Rage Potato").addBoolean("Rage Potato Smart Mode", true,
                "Whether to use a Rage Potato as soon as its resistance has run out");
        potato.smartUse = count -> resistance.get() && mc.thePlayer.getActivePotionEffect(Potion.resistance) == null;
        rule(config, "Fractured Soul", 10, 5, 20, "§bFractured Soul");
        rule(config, "AAA-Rated Steak", 10, 5, 200, "§6AAA-Rated Steak");
        rule(config, "Gold Nano-factory", 10, 64, 20, "§6Gold Nano-factory");
        AutoUseRule aura = rule(config, "Aura of Protection", 10, 2, 80, "§aAura of Protection");
        BooleanOption streak = config.getOrCreateGroup("Aura of Protection").addBoolean("Aura of Protection Smart Mode",
                true, "Whether to use an Aura of Protection on the kill before every tenth one");
        aura.smartUse = count -> streak.get() && count >= 2 && beforeTenthKill();
        rule(config, "First-Aid Egg", 10, -1, -1, "§cFirst-Aid Egg").includeAbsorption = false;
        ModuleToggle.register(config, false, 0, this::enable, this::disable);
    }

    private void enable() {
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, -1, this::update);
        EventBus.CLIENT.register(this, InputUpdateEndEvent.class, this::input);
    }

    private void disable() {
        EventBus.CLIENT.unregister(this);
        restoreSlot();
        putBack();
        usedThisTick = false;
    }

    private AutoUseRule rule(ModuleConfig config, String name, int health, int stock, int cooldown, String... names) {
        AutoUseRule rule = new AutoUseRule(config.getOrCreateGroup(name), name, health, stock, cooldown, names);
        rules.add(rule);
        return rule;
    }

    private boolean beforeTenthKill() {
        for (String line : HypixelUtils.scoreboardLines()) {
            Matcher match = STREAK.matcher(EnumChatFormatting.getTextWithoutFormattingCodes(line));
            if (match.find() && Integer.parseInt(match.group(1)) % 10 == 9) return true;
        }
        return false;
    }

    private void restoreSlot() {
        if (originalSlot == -1) return;
        if (mc.thePlayer != null) mc.thePlayer.inventory.currentItem = originalSlot;
        originalSlot = -1;
    }

    private void putBack() {
        if (pulled == null) return;
        if (displaced != null && mc.thePlayer != null) items.restore(workspace, displaced);
        pulled = null;
        displaced = null;
    }

    private void update(ClientTickStartEvent event) {
        usedThisTick = false;
        if (mc.thePlayer == null) {
            originalSlot = -1;
            pulled = null;
            return;
        }
        if (!HypixelUtils.isInPit()) {
            pulled = null;
            return;
        }
        tick++;
        if (mc.currentScreen instanceof GuiContainer) return;
        restoreSlot();
        boolean inSpawn = PitUtils.inSpawn(mc.thePlayer);
        if (pulled != null) {
            if (!inSpawn && pulled.find(mc.thePlayer, tick) >= 0) remaining = pullBackDelay.get();
            else if (remaining-- <= 0) putBack();
        }
        if (inSpawn || mc.thePlayer.isUsingItem() || ((AccessorPlayerControllerMP) mc.playerController).isHittingBlock()
                || !order.allows(PacketAction.USE)) return;
        for (AutoUseRule rule : rules) {
            int slot = rule.find(mc.thePlayer, tick);
            if (slot < 0) continue;
            if (slot >= 9) {
                if (pulled == null) {
                    workspace = items.workspaceSlot();
                    remaining = pullBackDelay.get();
                    pulled = rule;
                    Predicate<ItemStack> previous = items.equip(workspace, rule::matches);
                    displaced = previous.test(null) ? null : previous;
                }
                continue;
            }
            InventoryPlayer inventory = mc.thePlayer.inventory;
            originalSlot = inventory.currentItem;
            usedThisTick = true;
            inventory.currentItem = slot;
            if (mc.playerController.sendUseItem(mc.thePlayer, mc.theWorld, inventory.getCurrentItem())) {
                mc.getItemRenderer().resetEquippedProgress2();
            }
            rule.lastUse = tick;
            return;
        }
    }

    private void input(InputUpdateEndEvent event) {
        if (!usedThisTick) return;
        for (KeyBinding key : mc.gameSettings.keyBindsHotbar) ((AccessorKeyBinding) key).setPressTime(0);
    }
}
