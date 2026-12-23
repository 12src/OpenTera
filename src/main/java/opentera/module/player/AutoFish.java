package opentera.module.player;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import opentera.config.ModuleConfig;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public class AutoFish implements Module {
    private boolean waitingToCast;
    private boolean hookRose;
    private int nextAction;
    private int ticks;

    @Override
    public String getName() {
        return "AutoFish";
    }

    @Override
    public Category getCategory() {
        return Category.PLAYER;
    }

    @Override
    public String getDescription() {
        return "Reels the fishing rod in the moment a fish bites and casts it out again";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, this::onTick);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
        waitingToCast = false;
        hookRose = false;
    }

    public void onTick(ClientTickStartEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return;
        ItemStack held = mc.thePlayer.getHeldItem();
        if (held == null || held.getItem() != Items.fishing_rod) {
            waitingToCast = false;
            hookRose = false;
            return;
        }
        if (++ticks < nextAction || mc.currentScreen instanceof GuiContainer) return;
        if (waitingToCast && mc.thePlayer.fishEntity == null) {
            waitingToCast = false;
            nextAction = ticks + 20;
            useRod(mc);
        }
        EntityFishHook hook = mc.thePlayer.fishEntity;
        if (hook == null || !hook.isInWater()) return;
        double rise = hook.posY - hook.prevPosY;
        if (rise > 0) hookRose = true;
        if (!hookRose || rise >= -0.05) return;
        hookRose = false;
        waitingToCast = true;
        nextAction = ticks + 10;
        useRod(mc);
    }

    private void useRod(Minecraft mc) {
        if (mc.playerController.sendUseItem(mc.thePlayer, mc.theWorld, mc.thePlayer.getHeldItem())) {
            mc.getItemRenderer().resetEquippedProgress2();
        }
    }
}
