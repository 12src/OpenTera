package opentera.module.player;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.input.MouseAction;
import opentera.event.input.MouseActionEvent;
import opentera.game.pit.PitUtils;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.module.combat.KillAura;
import opentera.module.pit.swap.DarkSwap;
import opentera.module.pit.swap.ItemSwap;
import opentera.module.pit.swap.SwapItems;

public final class AutoTool implements Module {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ItemSwap items;
    private final DarkSwap dark;
    private final PacketOrder order;
    private final KillAura aura;
    private BooleanOption fromInventory;
    private BooleanOption ignoreInteractive;
    private int previous = -1;
    private int selected = -1;

    public AutoTool(ItemSwap items, DarkSwap dark, PacketOrder order, KillAura aura) {
        this.items = items;
        this.dark = dark;
        this.order = order;
        this.aura = aura;
    }

    @Override
    public String getName() {
        return "AutoTool";
    }

    @Override
    public Category getCategory() {
        return Category.PLAYER;
    }

    @Override
    public String getDescription() {
        return "Switches to the fastest tool for the block you start breaking";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        fromInventory = general.addBoolean("From Inventory", true,
                "Whether a tool deeper in the inventory is swapped into the slot you hold");
        ignoreInteractive = general.addBoolean("Ignore Interactive", true,
                "Whether blocks you open, like an ender chest, are left alone");
        ModuleToggle.register(config, false, 0, this::enable, this::disable);
    }

    private void enable() {
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, this::selectWeapon);
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, this::restore);
        EventBus.CLIENT.register(this, MouseActionEvent.class, this::mouse);
    }

    private void disable() {
        EventBus.CLIENT.unregister(this);
        previous = -1;
    }

    private void restore(ClientTickStartEvent event) {
        if (previous == -1 || mc.thePlayer == null) return;
        if (mc.thePlayer.inventory.currentItem != selected) {
            previous = -1;
            return;
        }
        if (mc.currentScreen == null && mc.gameSettings.keyBindAttack.isKeyDown()) return;
        if (aura.isAttacking() || !order.allows(PacketAction.SLOT)) return;
        mc.thePlayer.inventory.currentItem = previous;
        previous = -1;
    }

    private void selectWeapon(ClientTickStartEvent event) {
        if (mc.thePlayer == null || !aura.isAttacking() || mc.playerController.isInCreativeMode()
                || PitUtils.isWeapon(mc.thePlayer.getHeldItem())) return;
        int limit = fromInventory.get() ? 36 : 9;
        for (int i = 0; i < limit; i++) {
            if (PitUtils.isWeapon(mc.thePlayer.inventory.mainInventory[i])) {
                select(i);
                break;
            }
        }
    }

    private float strength(ItemStack stack, Block block) {
        if (stack == null) return 1;
        float speed = stack.getStrVsBlock(block);
        int level = EnchantmentHelper.getEnchantmentLevel(Enchantment.efficiency.effectId, stack);
        return speed > 1 && level > 0 ? speed + (level * level + 1) : speed;
    }

    private boolean select(int slot) {
        InventoryPlayer inventory = mc.thePlayer.inventory;
        if (slot < 9) {
            if (!order.allows(PacketAction.SLOT)) return false;
            if (previous == -1) previous = inventory.currentItem;
            selected = slot;
            inventory.currentItem = slot;
            return false;
        }
        int current = inventory.currentItem;
        if (items.hasManualTarget(current)) return false;
        dark.relinquish(current);
        items.equip(current, SwapItems.identity(mc.thePlayer.inventory.mainInventory[slot]));
        return true;
    }

    private void mouse(MouseActionEvent event) {
        if (event.isCancelled() || event.getAction() == MouseAction.USE || mc.currentScreen != null
                || !mc.inGameHasFocus || !mc.gameSettings.keyBindAttack.isKeyDown()
                || mc.playerController.isInCreativeMode() || aura.isAttacking()) return;
        MovingObjectPosition hit = mc.objectMouseOver;
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
        Block block = mc.theWorld.getBlockState(hit.getBlockPos()).getBlock();
        if (block.getMaterial() == Material.air || ignoreInteractive.get()
                && (block instanceof BlockContainer || block == Blocks.crafting_table || block == Blocks.anvil)) return;
        int slot = -1;
        float best = strength(mc.thePlayer.getHeldItem(), block);
        int limit = fromInventory.get() ? 36 : 9;
        for (int i = 0; i < limit; i++) {
            float speed = strength(mc.thePlayer.inventory.mainInventory[i], block);
            if (speed <= best) continue;
            best = speed;
            slot = i;
        }
        if (slot != -1 && select(slot) && event.getAction() == MouseAction.ATTACK) event.setCancelled(true);
    }
}
