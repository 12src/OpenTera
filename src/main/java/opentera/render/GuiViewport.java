package opentera.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;

public final class GuiViewport {
    private static final float BASE_WIDTH = 1420;
    private static final float BASE_HEIGHT = 820;
    private static final float MAX_WIDTH = 1920;
    private static final float MAX_HEIGHT = 1080;

    private static float width = BASE_WIDTH;
    private static float height = BASE_HEIGHT;
    private static float scale = 1;
    private static double unitsPerPixel = 1;

    private GuiViewport() {}

    public static void updateResolution() {
        Minecraft client = Minecraft.getMinecraft();
        ScaledResolution resolution = new ScaledResolution(client);
        double limit = Math.min(MAX_WIDTH / BASE_WIDTH, MAX_HEIGHT / BASE_HEIGHT);
        double fit = Math.min(client.displayWidth / BASE_WIDTH, client.displayHeight / BASE_HEIGHT);
        double pixelsPerUnit = Math.max(1.0e-4, Math.min(limit, fit));
        scale = (float) (pixelsPerUnit / (client.displayWidth / resolution.getScaledWidth_double()));
        width = resolution.getScaledWidth() / scale;
        height = resolution.getScaledHeight() / scale;
        unitsPerPixel = Math.max(0.02, 1 / pixelsPerUnit);
    }

    public static float width() {
        return width;
    }

    public static float height() {
        return height;
    }

    // Minecraft's GUI scale and the mod's logical units both differ from framebuffer pixels.
    public static float scale() {
        return scale;
    }

    static double unitsPerPixel() {
        return unitsPerPixel;
    }
}
