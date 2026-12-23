package opentera.module.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import opentera.config.DoubleOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.input.MouseAction;
import opentera.event.input.MouseActionEvent;
import opentera.event.player.AttackEntityEvent;
import opentera.event.player.HeldSlotSyncEvent;
import opentera.event.render.EquippedItemUpdateEvent;
import opentera.game.input.ClickUtils;
import opentera.mixin.AccessorItemRenderer;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public class AttributeSwap implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private IntOption cps;
    private DoubleOption variance;
    private IntOption attackSlot;
    private IntOption swapSlot;
    private boolean enabled;
    private boolean swapTick;
    private boolean wasSwapped;
    private int tick;

    @Override
    public String getSuffix() {
        return cps.get() + " cps";
    }

    @Override
    public String getName() {
        return "AttributeSwap";
    }

    @Override
    public Category getCategory() {
        return Category.COMBAT;
    }

    @Override
    public String getDescription() {
        return "Swaps between two swords every tick while holding the first, hitting with the first's enchantments on top of the second's attack damage";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        cps = general.addInt("CPS", 10, 1, 10, "",
                "How many attacks KillAura and AutoClicker send each second while this is swapping");
        variance = general.addDouble("Variance", 0.3, 0, 1, 1, "", "How much that rate drifts from one second to the next");
        attackSlot = general.addInt("Attack Slot", 1, 1, 9, "",
                "Hotbar slot of the sword every hit is made with, lending it its enchantments; swapping runs only while it is selected");
        swapSlot = general.addInt("Swap Slot", 2, 1, 9, "",
                "Hotbar slot of the sword held between hits, whose attack damage every hit carries");
        ModuleToggle.register(config, false, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        enabled = true;
        EventBus.CLIENT.register(this, AttackEntityEvent.class, this::onAttack);
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, this::onTick);
        EventBus.CLIENT.register(this, EquippedItemUpdateEvent.class, this::onEquip);
        EventBus.CLIENT.register(this, HeldSlotSyncEvent.class, this::onSync);
        EventBus.CLIENT.register(this, MouseActionEvent.class, this::onMouse);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
        enabled = swapTick = wasSwapped = false;
    }

    private boolean active() {
        return enabled && mc.thePlayer != null && !(mc.currentScreen instanceof GuiContainer)
                && mc.thePlayer.inventory.currentItem == attackSlot.get() - 1;
    }

    public boolean shouldClick(int normalCps, double normalVariance, int normalTick, int offset) {
        if (!active()) return ClickUtils.shouldClick(normalCps, normalVariance, normalTick + offset);
        if (swapTick == (offset % 2 == 0)) return false;
        return ClickUtils.shouldClick(cps.get() * 2, variance.get() * 4, Math.floorDiv(tick + offset, 2));
    }

    public void onTick(ClientTickStartEvent event) {
        tick++;
        swapTick = !swapTick && active();
    }

    public void onAttack(AttackEntityEvent event) {
        if (swapTick && active()) event.setCancelled(true);
    }

    public void onMouse(MouseActionEvent event) {
        if (event.getAction() == MouseAction.ATTACK && swapTick && active()) event.setCancelled(true);
    }

    public void onSync(HeldSlotSyncEvent event) {
        if (event.getSlot() == attackSlot.get() - 1 && swapTick && active()) event.setSlot(swapSlot.get() - 1);
    }

    public void onEquip(EquippedItemUpdateEvent event) {
        boolean swapped = swapTick && active();
        if (swapped) {
            event.setStack(mc.thePlayer.inventory.mainInventory[swapSlot.get() - 1]);
        }
        if (swapped || wasSwapped) {
            ((AccessorItemRenderer) mc.getItemRenderer()).setItemToRender(event.getStack());
        }
        wasSwapped = swapped;
    }
}
