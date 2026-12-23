package opentera.module.player;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import opentera.config.BooleanOption;
import opentera.config.DoubleOption;
import opentera.config.IntOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.game.input.ClickUtils;
import opentera.mixin.AccessorMinecraft;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;

public class FastPlace implements Module {
    private IntOption cps;
    private DoubleOption variance;
    private BooleanOption cake;
    private BooleanOption obsidian;
    private int tick;

    @Override
    public String getSuffix() {
        return cps.get() + " cps";
    }

    @Override
    public String getName() {
        return "FastPlace";
    }

    @Override
    public Category getCategory() {
        return Category.PLAYER;
    }

    @Override
    public String getDescription() {
        return "Removes the delay between right clicks while placing blocks";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        cps = general.addInt("CPS", 20, 1, 20, "", "How many right clicks are sent each second");
        variance = general.addDouble("Variance", 0, 0, 3, 1, "",
                "How much the clicks per second drifts from one second to the next");
        cake = general.addBoolean("Cake", true, "Whether to also apply while looking at a cake");
        obsidian = general.addBoolean("Obsidian", true, "Whether to also apply while looking at obsidian");
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, ClientTickStartEvent.class, this::onTick);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
    }

    public void onTick(ClientTickStartEvent event) {
        tick++;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || !canPlace(mc)) return;
        if (ClickUtils.shouldClick(cps.get(), variance.get(), tick)) {
            ((AccessorMinecraft) mc).setRightClickDelayTimer(0);
        }
    }

    private boolean canPlace(Minecraft mc) {
        MovingObjectPosition hit = mc.objectMouseOver;
        if (mc.theWorld != null && hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
                && hit.getBlockPos() != null) {
            Block block = mc.theWorld.getBlockState(hit.getBlockPos()).getBlock();
            if (block == Blocks.cake && cake.get() || block == Blocks.obsidian && obsidian.get()) return true;
        }
        ItemStack held = mc.thePlayer.getHeldItem();
        return held != null && held.getItem() instanceof ItemBlock;
    }
}
