package opentera.module.pit;

import net.minecraft.client.Minecraft;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import opentera.config.ColorOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.render.RenderWorldEvent;
import opentera.game.pit.PitMapType;
import opentera.game.pit.PitUtils;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.render.WorldRenderUtils;

public class SewerEsp implements Module {
    private ColorOption fill;
    private ColorOption outline;

    @Override
    public String getName() {
        return "SewerESP";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Highlights the treasure chests hidden in the sewer of the Castle map";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup group = config.getOrCreateGroup("General");
        fill = group.addColor("Box Color", 0x80FFAA00, "Colour the chests are filled with");
        outline = group.addColor("Outline Color", 0x80FFAA00, "Colour of the edges of the box");
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, RenderWorldEvent.class, this::onRender);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
    }

    private static boolean inSewer(double x, double y, double z) {
        return x > 10 && x < 120 && z > 10 && z < 90 && y < 65;
    }

    public void onRender(RenderWorldEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!inSewer(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ)) return;
        if (PitUtils.currentMap() != PitMapType.CASTLE) return;
        for (TileEntity tile : mc.theWorld.loadedTileEntityList) {
            if (!(tile instanceof TileEntityChest)) continue;
            BlockPos pos = tile.getPos();
            if (!inSewer(pos.getX(), pos.getY(), pos.getZ())) continue;
            AxisAlignedBB box = new AxisAlignedBB(pos, pos.add(1, 1, 1));
            WorldRenderUtils.fill(box, fill.get());
            WorldRenderUtils.outline(box, 1, outline.get());
        }
    }
}
