package opentera.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import opentera.event.EventBus;
import opentera.event.render.RenderEntityTicksEvent;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL32;

public class WorldRenderUtils {
    private static final Minecraft CLIENT = Minecraft.getMinecraft();
    private static final double[][] CORNERS = {
            {0, 0, 0}, {1, 0, 0}, {1, 0, 1}, {0, 0, 1},
            {0, 1, 0}, {1, 1, 0}, {1, 1, 1}, {0, 1, 1}
    };
    private static final int[][] FACES = {
            {0, 1, 2, 3}, {4, 7, 6, 5}, {0, 4, 5, 1}, {1, 5, 6, 2}, {2, 6, 7, 3}, {3, 7, 4, 0}
    };
    private static final int[][] EDGES = {
            {0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}
    };

    public static void beginOverlay() {
        GlStateManager.disableTexture2D();
        GlStateManager.disableAlpha();
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.enableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glHint(GL11.GL_LINE_SMOOTH_HINT, GL11.GL_NICEST);
        GL11.glEnable(GL32.GL_DEPTH_CLAMP);
    }

    public static void endOverlay() {
        GL11.glDisable(GL32.GL_DEPTH_CLAMP);
        GL11.glDisable(GL11.GL_LINE_SMOOTH);
        GlStateManager.disableBlend();
        GlStateManager.depthMask(true);
        GlStateManager.enableDepth();
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1, 1, 1, 1);
    }

    public static Vec3 position(Entity entity, float partialTicks) {
        RenderEntityTicksEvent event = new RenderEntityTicksEvent(entity);
        event.setPartialTicks(partialTicks);
        EventBus.CLIENT.post(event);
        float t = event.getPartialTicks();
        return new Vec3(entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * t,
                entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * t,
                entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * t);
    }

    public static AxisAlignedBB bounds(Entity entity, float partialTicks) {
        Vec3 pos = position(entity, partialTicks);
        double radius = entity.width / 2.0F + 0.05;
        return new AxisAlignedBB(pos.xCoord - radius, pos.yCoord, pos.zCoord - radius,
                pos.xCoord + radius, pos.yCoord + entity.height + 0.1, pos.zCoord + radius);
    }

    public static void vertex(WorldRenderer buffer, double x, double y, double z, int color) {
        RenderManager view = CLIENT.getRenderManager();
        coloredVertex(buffer, x - view.viewerPosX, y - view.viewerPosY, z - view.viewerPosZ, color);
    }

    private static void coloredVertex(WorldRenderer buffer, double x, double y, double z, int color) {
        buffer.pos(x, y, z).color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24).endVertex();
    }

    public static void fill(AxisAlignedBB box, int color) {
        drawBox(box, color, color, true, false, 0);
    }

    public static void fill(AxisAlignedBB box, int bottom, int top) {
        drawBox(box, bottom, top, false, false, 0);
    }

    public static void outline(AxisAlignedBB box, double width, int color) {
        outline(box, width, color, color);
    }

    public static void outline(AxisAlignedBB box, double width, int bottom, int top) {
        drawBox(box, bottom, top, true, true, width);
    }

    private static void drawBox(AxisAlignedBB box, int bottom, int top, boolean cull, boolean lines, double width) {
        beginOverlay();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        if (!cull) GlStateManager.disableCull();
        if (lines) GL11.glLineWidth((float) width);
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer buffer = tessellator.getWorldRenderer();
        buffer.begin(lines ? GL11.GL_LINES : GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (int[] indices : lines ? EDGES : FACES) {
            for (int index : indices) {
                double[] corner = CORNERS[index];
                double x = box.minX + (box.maxX - box.minX) * corner[0];
                double y = box.minY + (box.maxY - box.minY) * corner[1];
                double z = box.minZ + (box.maxZ - box.minZ) * corner[2];
                vertex(buffer, x, y, z, corner[1] == 0 ? bottom : top);
            }
        }
        tessellator.draw();
        if (!lines) GlStateManager.enableCull();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        endOverlay();
    }

    public static void label(String text, double x, double y, double z, float scale, float offset,
                             boolean depthTest, int border) {
        RenderManager view = CLIENT.getRenderManager();
        int half = CLIENT.fontRendererObj.getStringWidth(text) / 2;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x - view.viewerPosX, y - view.viewerPosY, z - view.viewerPosZ);
        GL11.glNormal3f(0, 1, 0);
        GlStateManager.rotate(-view.playerViewY, 0, 1, 0);
        GlStateManager.rotate(CLIENT.gameSettings.thirdPersonView == 2 ? -view.playerViewX : view.playerViewX, 1, 0, 0);
        GlStateManager.translate(0, offset, 0);
        GlStateManager.scale(-scale, -scale, scale);
        GlStateManager.disableLighting();
        GlStateManager.depthMask(false);
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
        GlStateManager.disableTexture2D();
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer buffer = tessellator.getWorldRenderer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        quad(buffer, -half - 1, -1, half + 1, 8, 0x3F000000);
        if (border != 0) {
            quad(buffer, -half - 2, -2, half + 2, -1, border);
            quad(buffer, -half - 2, 8, half + 2, 9, border);
            quad(buffer, -half - 2, -1, -half - 1, 8, border);
            quad(buffer, half + 1, -1, half + 2, 8, border);
        }
        tessellator.draw();
        GlStateManager.enableTexture2D();
        CLIENT.fontRendererObj.drawString(text, -half, 0, 0x20FFFFFF);
        if (depthTest) {
            GlStateManager.enableDepth();
            GlStateManager.depthMask(true);
        }
        CLIENT.fontRendererObj.drawString(text, -half, 0, -1);
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.popMatrix();
    }

    private static void quad(WorldRenderer buffer, double left, double top, double right, double bottom, int color) {
        coloredVertex(buffer, left, top, 0, color);
        coloredVertex(buffer, left, bottom, 0, color);
        coloredVertex(buffer, right, bottom, 0, color);
        coloredVertex(buffer, right, top, 0, color);
    }
}
