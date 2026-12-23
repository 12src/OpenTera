package opentera.module.pit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.MovingObjectPosition;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.input.HotbarScrollEvent;
import opentera.event.input.InputUpdateStartEvent;
import opentera.game.pit.PitEnchantmentType;
import opentera.game.pit.PitMysticItem;
import opentera.game.pit.PitUtils;
import opentera.mixin.AccessorItemRenderer;
import opentera.mixin.AccessorKeyBinding;
import opentera.mixin.AccessorMinecraft;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public class SmartBlock implements Module {
    private BooleanOption bulletTime;
    private BooleanOption bruiser;
    private BooleanOption preferBulletTime;
    private BooleanOption emptyHand;
    private BooleanOption blockHit;
    private BooleanOption postponeKeys;
    private BooleanOption disableWhenVenomed;
    private int originalSlot = -1;
    private int blockingSlot = -1;
    private int scroll;
    private int pendingSlot = -1;

    @Override
    public String getName() {
        return "SmartBlock";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Blocks with a Bullet Time or Bruiser weapon from the hotbar, then swaps back";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup group = config.getOrCreateGroup("General");
        bulletTime = group.addBoolean("Use Bullet Time", true, "Whether to block with Bullet Time on right click");
        bruiser = group.addBoolean("Use Bruiser", true, "Whether to block with Bruiser on right click");
        preferBulletTime = group.addBoolean("Prefer Bullet Time", true, "Whether to prefer Bullet Time over Bruiser");
        emptyHand = group.addBoolean("Empty Hand", true, "Whether to block while holding no item");
        blockHit = group.addBoolean("Block Hit", false, "Whether to cancel blocking on left click");
        postponeKeys = group.addBoolean("Postpone Hotbar Keys", true,
                "Whether a number key pressed while blocking takes effect after the swap back rather than breaking it");
        disableWhenVenomed = group.addBoolean("Disable When Venomed", true,
                "Whether to skip blocking while you are poisoned by Combo: Venom");
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, HotbarScrollEvent.class, this::onScroll);
        EventBus.CLIENT.register(this, InputUpdateStartEvent.class, this::onInput);
        EventBus.CLIENT.register(this, InputUpdateStartEvent.class, this::deferHotbarKeys);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
        EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
        if (player != null) restore(player);
        originalSlot = -1;
        resetInput();
    }

    public void onScroll(HotbarScrollEvent event) {
        if (originalSlot == -1 || event.getDirection() == 0) return;
        scroll = event.getDirection();
        event.setCancelled(true);
    }

    public void deferHotbarKeys(InputUpdateStartEvent event) {
        if (!postponeKeys.get() || originalSlot == -1) return;
        KeyBinding[] keys = Minecraft.getMinecraft().gameSettings.keyBindsHotbar;
        for (int i = 0; i < 9; i++) {
            boolean pressed = false;
            while (keys[i].isPressed()) pressed = true;
            if (pressed) pendingSlot = i;
        }
    }

    public void onInput(InputUpdateStartEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.thePlayer;
        boolean attacking = mc.gameSettings.keyBindAttack.isKeyDown() && blockHit.get();
        if (!mc.gameSettings.keyBindUseItem.isKeyDown() || attacking) {
            restore(player);
            if (attacking && canSwap(player.getHeldItem())) {
                ((AccessorKeyBinding) mc.gameSettings.keyBindUseItem).setPressTime(0);
                ((AccessorMinecraft) mc).setRightClickDelayTimer(1);
            }
            resetInput();
            return;
        }
        if (blockingSlot != -1) return;
        MovingObjectPosition hit = mc.objectMouseOver;
        if (hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
                && mc.theWorld.getBlockState(hit.getBlockPos()).getBlock() == Blocks.ender_chest) return;
        if (disableWhenVenomed.get() && player.getActivePotionEffect(Potion.poison) != null) return;
        if (!canSwap(player.getHeldItem())) return;
        PitMysticItem held = PitMysticItem.fromItemStack(player.getHeldItem());
        if (held != null && (held.hasEnchantment(PitEnchantmentType.S_BULLET_TIME)
                || held.hasEnchantment(PitEnchantmentType.S_BRUISER))) return;
        int bulletSlot = bulletTime.get() ? findSlot(player, PitEnchantmentType.S_BULLET_TIME) : -1;
        int bruiserSlot = bruiser.get() ? findSlot(player, PitEnchantmentType.S_BRUISER) : -1;
        if (bulletSlot != -1 && bruiserSlot != -1) {
            blockingSlot = preferBulletTime.get() ? bulletSlot : bruiserSlot;
        } else {
            blockingSlot = Math.max(bulletSlot, bruiserSlot);
        }
        if (blockingSlot == -1) return;
        originalSlot = player.inventory.currentItem;
        select(player, blockingSlot);
    }

    private boolean canSwap(ItemStack stack) {
        return stack == null ? emptyHand.get() : PitUtils.isWeapon(stack);
    }

    private void restore(EntityPlayerSP player) {
        if (originalSlot == -1) return;
        if (blockingSlot == player.inventory.currentItem) {
            if (scroll != 0) {
                originalSlot = Math.floorMod(originalSlot - Integer.signum(scroll), 9);
                scroll = 0;
            }
            if (pendingSlot != -1) {
                originalSlot = pendingSlot;
                pendingSlot = -1;
            }
            select(player, originalSlot);
        }
        originalSlot = -1;
    }

    private void resetInput() {
        blockingSlot = -1;
        scroll = 0;
        pendingSlot = -1;
    }

    private static void select(EntityPlayerSP player, int slot) {
        player.inventory.currentItem = slot;
        ((AccessorItemRenderer) Minecraft.getMinecraft().getItemRenderer()).setItemToRender(player.inventory.mainInventory[slot]);
    }

    private static int findSlot(EntityPlayerSP player, PitEnchantmentType enchantment) {
        for (int i = 0; i < 9; i++) {
            PitMysticItem item = PitMysticItem.fromItemStack(player.inventory.mainInventory[i]);
            if (item != null && item.hasEnchantment(enchantment)) return i;
        }
        return -1;
    }
}
