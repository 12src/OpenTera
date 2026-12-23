package opentera.module.pit.bow;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.event.input.HotbarScrollEvent;
import opentera.event.input.InputUpdateStartEvent;
import opentera.event.player.ItemUseStopEvent;
import opentera.game.pit.PitEnchantmentType;
import opentera.game.pit.PitMysticItem;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public class BetterMegaLongbow implements Module {
    private BooleanOption postponeHotbarKeys;
    private int pendingScroll;
    private int pendingSlot = -1;
    private boolean replayingScroll;

    @Override
    public String getName() {
        return "BetterMegaLongbow";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Holds a Mega Longbow charged past the tick a hotbar change would have swallowed the shot";
    }

    @Override
    public void init(ModuleConfig config) {
        postponeHotbarKeys = config.getOrCreateGroup("General").addBoolean("Postpone Hotbar Keys", true,
                "Whether a number key pressed while the bow is drawn takes effect after the shot rather than swallowing it");
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, this::onTick);
        EventBus.CLIENT.register(this, HotbarScrollEvent.class, this::onScroll);
        EventBus.CLIENT.register(this, InputUpdateStartEvent.class, this::onInput);
        EventBus.CLIENT.register(this, ItemUseStopEvent.class, this::onRelease);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
        pendingScroll = 0;
        pendingSlot = -1;
        replayingScroll = false;
    }

    private boolean holdingMegaLongbow() {
        PitMysticItem item = PitMysticItem.fromItemStack(Minecraft.getMinecraft().thePlayer.getHeldItem());
        return item != null && item.hasEnchantment(PitEnchantmentType.B_MEGA_LONGBOW);
    }

    public void onRelease(ItemUseStopEvent event) {
        if (event.isCancelled() || !holdingMegaLongbow()) return;
        if (Minecraft.getMinecraft().thePlayer.getItemInUseDuration() <= 3) event.setCancelled(true);
    }

    public void onScroll(HotbarScrollEvent event) {
        if (replayingScroll || event.getDirection() == 0) return;
        if (!Minecraft.getMinecraft().thePlayer.isUsingItem() || !holdingMegaLongbow()) return;
        pendingScroll = event.getDirection();
        event.setCancelled(true);
    }

    public void onInput(InputUpdateStartEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!postponeHotbarKeys.get() || !mc.thePlayer.isUsingItem() || !holdingMegaLongbow()) return;
        for (int i = 0; i < 9; i++) {
            KeyBinding key = mc.gameSettings.keyBindsHotbar[i];
            boolean pressed = false;
            while (key.isPressed()) pressed = true;
            if (pressed) pendingSlot = i;
        }
    }

    public void onTick(ClientTickStartEvent event) {
        if (pendingScroll == 0 && pendingSlot == -1) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return;
        if (pendingScroll != 0) {
            replayingScroll = true;
            try {
                mc.thePlayer.inventory.changeCurrentItem(pendingScroll);
            } finally {
                replayingScroll = false;
            }
            pendingScroll = 0;
        }
        if (pendingSlot != -1) {
            mc.thePlayer.inventory.currentItem = pendingSlot;
            pendingSlot = -1;
        }
    }
}
