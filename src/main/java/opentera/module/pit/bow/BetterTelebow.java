package opentera.module.pit.bow;

import net.minecraft.client.Minecraft;
import opentera.config.ModuleConfig;
import opentera.event.EventBus;
import opentera.event.input.MovementInputUpdateEvent;
import opentera.event.player.ItemUseStopEvent;
import opentera.game.pit.PitEnchantmentType;
import opentera.game.pit.PitMysticItem;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public class BetterTelebow implements Module {
    private boolean pendingRelease;

    @Override
    public String getName() {
        return "BetterTelebow";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Holds a Telebow shot for a tick and sneaks, so every release fires a teleport arrow";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, ItemUseStopEvent.class, -1, this::onRelease);
        EventBus.CLIENT.register(this, MovementInputUpdateEvent.class, this::onInput);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
        pendingRelease = false;
    }

    public void onRelease(ItemUseStopEvent event) {
        if (event.isCancelled()) return;
        if (pendingRelease) {
            pendingRelease = false;
            return;
        }
        PitMysticItem item = PitMysticItem.fromItemStack(Minecraft.getMinecraft().thePlayer.getHeldItem());
        if (item == null || !item.hasEnchantment(PitEnchantmentType.B_TELEBOW)) return;
        pendingRelease = true;
        event.setCancelled(true);
    }

    public void onInput(MovementInputUpdateEvent event) {
        if (!pendingRelease) return;
        if (!Minecraft.getMinecraft().thePlayer.isUsingItem()) {
            pendingRelease = false;
            return;
        }
        event.getMovementInput().sneak = true;
    }
}
