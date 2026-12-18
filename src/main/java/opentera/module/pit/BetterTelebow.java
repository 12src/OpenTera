package opentera.module.pit;

import net.minecraft.client.Minecraft;
import opentera.config.ModuleConfig;
import opentera.event.ItemUseStopEvent;
import opentera.event.MovementInputUpdateEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.pit.PitEnchantmentType;
import opentera.pit.PitMysticItem;
import opentera.util.ModuleUtils;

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
        ModuleUtils.init(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        ModuleUtils.events().register(this, ItemUseStopEvent.class, -1, this::onRelease);
        ModuleUtils.events().register(this, MovementInputUpdateEvent.class, this::onInput);
    }

    public void onDisable() {
        ModuleUtils.events().unregister(this);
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
