package opentera.module.pit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import opentera.config.BooleanOption;
import opentera.config.ColorOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.render.RenderWorldEvent;
import opentera.game.HypixelUtils;
import opentera.game.pit.PitMapType;
import opentera.game.pit.PitUtils;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.render.WorldRenderUtils;
import org.lwjgl.opengl.GL11;

public class RingHelper implements Module {
    private static final double[][] CORNERS = {{0.05, 0.05}, {0.95, 0.05}, {0.95, 0.95}, {0.05, 0.95}};
    private BooleanOption checkBlock;
    private ColorOption color;

    @Override
    public String getName() {
        return "RingHelper";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Outlines the outermost blocks of the Pit floor so you can see where the ring ends";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup group = config.getOrCreateGroup("General");
        checkBlock = group.addBoolean("Check Block", true, "Whether to only draw while you are holding a block");
        color = group.addColor("Color", -1, "Colour the ring is drawn in");
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, RenderWorldEvent.class, this::onRender);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
    }

    private static void corner(WorldRenderer buffer, BlockPos pos, double[] offset, int color) {
        WorldRenderUtils.vertex(buffer, pos.getX() + offset[0], pos.getY(), pos.getZ() + offset[1], color);
    }

    public void onRender(RenderWorldEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!HypixelUtils.isInPit() || mc.thePlayer.getDistanceSq(0, mc.thePlayer.posY, 0) > 500) return;
        if (checkBlock.get()) {
            ItemStack held = mc.thePlayer.getHeldItem();
            if (held == null || !(held.getItem() instanceof ItemBlock)) return;
        }
        PitMapType map = PitUtils.currentMap();
        if (map == null) return;
        int argb = color.get();
        WorldRenderUtils.beginOverlay();
        GL11.glLineWidth(2);
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer buffer = tessellator.getWorldRenderer();
        buffer.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
        for (BlockPos pos : map.getRing()) {
            for (int i = 0; i < CORNERS.length; i++) {
                corner(buffer, pos, CORNERS[i], argb);
                corner(buffer, pos, CORNERS[(i + 1) % CORNERS.length], argb);
            }
        }
        tessellator.draw();
        WorldRenderUtils.endOverlay();
    }
}
