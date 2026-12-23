package opentera.render;

import java.awt.Color;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

public class GuiUtils {
    private static final Minecraft client = Minecraft.getMinecraft();
    private static final Map<List<Number>, double[][]> shadows = new ShadowCache(16, 0.75f, true);
    private static final double[] blurOffsets = blurOffsets();
    private static int blurTexture;

    public static int withAlpha(int color, int alpha) {
        return (alpha & 255) << 24 | color & 0xffffff;
    }

    public static int blend(int from, int to, float fraction) {
        float t = clamp(fraction, 0, 1);
        int result = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int start = from >>> shift & 255;
            int end = to >>> shift & 255;
            result |= (start + (int) ((end - start) * t)) << shift;
        }
        return result;
    }

    public static int redToGreen(float fraction) {
        return Color.HSBtoRGB(clamp(fraction, 0, 1) / 3, 1, 1);
    }

    public static double clamp(double value, double min, double max) {
        return value < min ? min : value > max ? max : value;
    }

    private static void begin() {
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
        GlStateManager.disableTexture2D();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
    }

    private static void end() {
        GlStateManager.enableAlpha();
        GlStateManager.enableCull();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.color(1, 1, 1, 1);
    }

    private static void vertex(WorldRenderer buffer, double x, double y, int color) {
        vertex(buffer, x, y, color, null);
    }

    private static void vertex(WorldRenderer buffer, double x, double y, int color, double[] texture) {
        buffer.pos(x, y, 0);
        if (texture != null) {
            buffer.tex((x - texture[0]) / texture[2] + texture[4], 1 - (y - texture[1]) / texture[3] + texture[5]);
        }
        buffer.color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24).endVertex();
    }

    public static void rect(double x, double y, double width, double height, int color) {
        if ((color >>> 24) != 0) gradient(x, y, width, height, color, color, color, color);
    }

    public static void gradient(double x, double y, double width, double height,
            int topLeft, int topRight, int bottomRight, int bottomLeft) {
        if (width <= 0 || height <= 0) return;
        begin();
        Tessellator tess = Tessellator.getInstance();
        WorldRenderer buffer = tess.getWorldRenderer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        vertex(buffer, x, y + height, bottomLeft);
        vertex(buffer, x + width, y + height, bottomRight);
        vertex(buffer, x + width, y, topRight);
        vertex(buffer, x, y, topLeft);
        tess.draw();
        end();
    }

    public static void triangle(double x1, double y1, double x2, double y2, double x3, double y3, int color) {
        polygon(new double[] {x1, y1, x2, y2, x3, y3}, color);
    }

    public static void line(double x1, double y1, double x2, double y2, double thickness, int color) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length == 0) return;
        double x = -dy / length * thickness / 2;
        double y = dx / length * thickness / 2;
        polygon(new double[] {x1 - x, y1 - y, x1 + x, y1 + y, x2 + x, y2 + y, x2 - x, y2 - y}, color);
    }

    private static void polygon(double[] points, int color) {
        int count = points.length / 2;
        if (count < 3 || (color >>> 24) == 0) return;
        double area = 0;
        double cx = 0;
        double cy = 0;
        for (int i = 0; i < points.length; i += 2) {
            int next = (i + 2) % points.length;
            area += points[i] * points[next + 1] - points[next] * points[i + 1];
            cx += points[i] / count;
            cy += points[i + 1] / count;
        }
        double sign = area < 0 ? -1 : 1;
        double[] path = new double[count * 4];
        for (int i = 0; i < points.length; i += 2) {
            int prev = (i + points.length - 2) % points.length;
            int next = (i + 2) % points.length;
            int offset = i * 2;
            path[offset] = points[i];
            path[offset + 1] = points[i + 1];
            double dx = points[i] - points[prev];
            double dy = points[i + 1] - points[prev + 1];
            double ex = points[next] - points[i];
            double ey = points[next + 1] - points[i + 1];
            double a = Math.hypot(dx, dy);
            double b = Math.hypot(ex, ey);
            if (a < 1e-9 || b < 1e-9) continue;
            double nx = sign * ey / b;
            double ny = -sign * ex / b;
            double mx = sign * dy / a + nx;
            double my = -sign * dx / a + ny;
            double length = Math.hypot(mx, my);
            if (length < 1e-6) {
                path[offset + 2] = nx;
                path[offset + 3] = ny;
            } else {
                mx /= length;
                my /= length;
                double miter = 1 / Math.max(0.25, mx * nx + my * ny);
                path[offset + 2] = mx * miter;
                path[offset + 3] = my * miter;
            }
        }
        fill(path, cx, cy, GuiViewport.unitsPerPixel(), color, null);
    }

    // Each point carries its outward normal so the edge fade stays one screen pixel wide.
    private static double[] outline(double x, double y, double w, double h, double radius, double spacing) {
        double r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        int segments = (int) clamp(Math.ceil(r / GuiViewport.unitsPerPixel() * Math.PI / 4), 3, 32);
        double[][] corners = {
                {x + r, y + r, 180}, {x + w - r, y + r, 270},
                {x + w - r, y + h - r, 0}, {x + r, y + h - r, 90}
        };
        double[][] edges = {
                {x + r, y, x + w - r, y, 0, -1},
                {x + w, y + r, x + w, y + h - r, 1, 0},
                {x + w - r, y + h, x + r, y + h, 0, 1},
                {x, y + h - r, x, y + r, -1, 0}
        };
        int[] edgeSteps = new int[4];
        int count = 4 * (segments + 1);
        for (int i = 0; i < 4; i++) {
            double[] edge = edges[i];
            double length = Math.hypot(edge[2] - edge[0], edge[3] - edge[1]);
            edgeSteps[i] = (int) Math.max(1, Math.ceil(length / Math.max(0.5, spacing)));
            count += edgeSteps[i] - 1;
        }
        double[] path = new double[count * 4];
        int index = 0;
        for (int i = 0; i < 4; i++) {
            double[] corner = corners[i];
            for (int step = 0; step <= segments; step++) {
                double angle = Math.toRadians(corner[2] + 90.0 * step / segments);
                double nx = Math.cos(angle);
                double ny = Math.sin(angle);
                path[index++] = corner[0] + nx * r;
                path[index++] = corner[1] + ny * r;
                path[index++] = nx;
                path[index++] = ny;
            }
            double[] edge = edges[i];
            double dx = edge[2] - edge[0];
            double dy = edge[3] - edge[1];
            int steps = edgeSteps[i];
            for (int step = 1; step < steps; step++) {
                double t = (double) step / steps;
                path[index++] = edge[0] + dx * t;
                path[index++] = edge[1] + dy * t;
                path[index++] = edge[4];
                path[index++] = edge[5];
            }
        }
        return path;
    }

    private static void strip(double[] path, double start, int from, double end, int to,
            IntUnaryOperator colors, double[] texture) {
        Tessellator tess = Tessellator.getInstance();
        WorldRenderer buffer = tess.getWorldRenderer();
        buffer.begin(GL11.GL_TRIANGLE_STRIP, texture == null
                ? DefaultVertexFormats.POSITION_COLOR : DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int i = 0; i <= path.length; i += 4) {
            int j = i % path.length;
            if (colors != null) {
                int rgb = colors.applyAsInt(j / 4);
                from = withAlpha(rgb, from >>> 24);
                to = withAlpha(rgb, to >>> 24);
            }
            vertex(buffer, path[j] + path[j + 2] * start, path[j + 1] + path[j + 3] * start, from, texture);
            vertex(buffer, path[j] + path[j + 2] * end, path[j + 1] + path[j + 3] * end, to, texture);
        }
        tess.draw();
    }

    private static void fill(double[] path, double cx, double cy, double fade, int color, double[] texture) {
        begin();
        if (texture != null) {
            GlStateManager.enableTexture2D();
            GlStateManager.color(1, 1, 1, 1);
        }
        Tessellator tess = Tessellator.getInstance();
        WorldRenderer buffer = tess.getWorldRenderer();
        buffer.begin(GL11.GL_TRIANGLE_FAN, texture == null
                ? DefaultVertexFormats.POSITION_COLOR : DefaultVertexFormats.POSITION_TEX_COLOR);
        vertex(buffer, cx, cy, color, texture);
        for (int i = 0; i <= path.length; i += 4) {
            int j = i % path.length;
            vertex(buffer, path[j] - path[j + 2] * fade / 2, path[j + 1] - path[j + 3] * fade / 2, color, texture);
        }
        tess.draw();
        strip(path, -fade / 2, color, fade / 2, withAlpha(color, 0), null, texture);
        end();
    }

    public static void roundedRect(double x, double y, double w, double h, double radius, int color) {
        if (w <= 0 || h <= 0 || (color >>> 24) == 0) return;
        if (radius <= 0) {
            rect(x, y, w, h, color);
            return;
        }
        fill(outline(x, y, w, h, radius, Double.MAX_VALUE), x + w / 2, y + h / 2,
                Math.min(GuiViewport.unitsPerPixel(), Math.min(w, h) / 2), color, null);
    }

    public static void stroke(double x, double y, double w, double h, double radius, double thickness, int color) {
        stroke(x, y, w, h, radius, thickness, color, Double.MAX_VALUE, null, GuiViewport.unitsPerPixel());
    }

    public static void rainbowStroke(double x, double y, double w, double h, double radius, double thickness,
            float hue, int alpha) {
        stroke(x, y, w, h, radius, thickness, withAlpha(0xffffff, alpha), 8, hue, 0);
    }

    private static void stroke(double x, double y, double w, double h, double radius, double thickness,
            int color, double spacing, Float hue, double fade) {
        if (w <= 0 || h <= 0 || thickness <= 0 || (color >>> 24) == 0) return;
        fade = Math.min(fade, Math.min(w, h) / 4);
        double[] path = outline(x, y, w, h, radius, spacing);
        int clear = withAlpha(color, 0);
        int solid = thickness < fade ? withAlpha(color, (int) ((color >>> 24) * (thickness / fade) + 0.5)) : color;
        double width = Math.max(thickness, fade);
        int count = path.length / 4;
        IntUnaryOperator colors = hue == null ? null : i -> Color.HSBtoRGB(hue + (float) i / count, 1, 1);
        begin();
        if (fade > 0) strip(path, fade / 2, clear, -fade / 2, solid, colors, null);
        if (width > fade) strip(path, -fade / 2, solid, -(width - fade / 2), solid, colors, null);
        if (fade > 0) strip(path, -(width - fade / 2), solid, -(width + fade / 2), clear, colors, null);
        end();
    }

    private static double erf(double x) {
        double a = Math.abs(x);
        double t = 1 / (1 + 0.3275911 * a);
        double p = t * (0.254829592 + t * (-0.284496736 + t * (1.421413741
                + t * (-1.453152027 + t * 1.061405429))));
        return (x < 0 ? -1 : 1) * (1 - p * Math.exp(-a * a));
    }

    private static double normalCdf(double x) {
        return 0.5 * (1 + erf(x / Math.sqrt(2)));
    }

    public static void shadow(double x, double y, double w, double h, double radius, double blur,
            double offsetY, int color) {
        if (w <= 0 || h <= 0 || blur <= 0 || (color >>> 24) == 0) return;
        List<Number> key = Arrays.asList(w, h, radius, blur, offsetY, color, GuiViewport.unitsPerPixel());
        double[][] strips = shadows.computeIfAbsent(key, ignored -> shadowMesh(w, h, radius, blur, offsetY, color));
        begin();
        Tessellator tess = Tessellator.getInstance();
        WorldRenderer buffer = tess.getWorldRenderer();
        for (double[] strip : strips) {
            buffer.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);
            for (int i = 0; i < strip.length; i += 3) {
                vertex(buffer, x + strip[i], y + strip[i + 1], (int) strip[i + 2]);
            }
            tess.draw();
        }
        end();
    }

    private static double[][] shadowMesh(double w, double h, double radius, double blur, double offsetY, int color) {
        double sigma = blur / 2;
        double extent = 2.5 * sigma + Math.abs(offsetY);
        double[] path = outline(0, 0, w, h, radius, sigma / 2);
        double start = -GuiViewport.unitsPerPixel();
        int count = path.length / 4;
        double[][] mesh = new double[8][];
        for (int ring = 0; ring < mesh.length; ring++) {
            double[] strip = mesh[ring] = new double[(count + 1) * 6];
            for (int i = 0; i < count; i++) {
                for (int edge = 0; edge < 2; edge++) {
                    double distance = start + (extent - start) * (ring + edge) / mesh.length;
                    double x = path[i * 4] + path[i * 4 + 2] * distance;
                    double y = path[i * 4 + 1] + path[i * 4 + 3] * distance;
                    double ax = normalCdf(x / sigma) - normalCdf((x - w) / sigma);
                    double ay = normalCdf((y - offsetY) / sigma) - normalCdf((y - (h + offsetY)) / sigma);
                    int j = i * 6 + edge * 3;
                    strip[j] = x;
                    strip[j + 1] = y;
                    strip[j + 2] = withAlpha(color, (int) ((color >>> 24) * ax * ay + 0.5));
                }
            }
            System.arraycopy(strip, 0, strip, count * 6, 6);
        }
        return mesh;
    }

    private static double[] blurOffsets() {
        double[] offsets = new double[26];
        for (int ring = 0; ring < 2; ring++) {
            for (int i = 0; i < 6; i++) {
                double angle = Math.toRadians(i * 60 + ring * 30);
                double radius = ring == 0 ? 1 : 0.55;
                int index = 2 + (ring * 6 + i) * 2;
                offsets[index] = Math.cos(angle) * radius;
                offsets[index + 1] = Math.sin(angle) * radius;
            }
        }
        return offsets;
    }

    public static void blur(double x, double y, double w, double h, double radius, double strength, double scale) {
        if (w <= 0 || h <= 0 || strength <= 0) return;
        ScaledResolution resolution = new ScaledResolution(client);
        double sx = client.displayWidth / resolution.getScaledWidth_double();
        double sy = client.displayHeight / resolution.getScaledHeight_double();
        int width = (int) Math.ceil(w * scale * sx);
        int height = (int) Math.ceil(h * scale * sy);
        int left = (int) (x * scale * sx);
        int bottom = (int) (client.displayHeight - (y + h) * scale * sy);
        if (width <= 0 || height <= 0) return;
        if (blurTexture == 0) {
            blurTexture = GL11.glGenTextures();
            GlStateManager.bindTexture(blurTexture);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        }
        double[] texture = {x, y, w, h, 0, 0};
        double offset = strength * scale / 2;
        double[] path = outline(x, y, w, h, radius, Double.MAX_VALUE);
        double fade = Math.min(GuiViewport.unitsPerPixel(), Math.min(w, h) / 2);
        for (int pass = 0; pass < 2; pass++) {
            GlStateManager.bindTexture(blurTexture);
            GL11.glCopyTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGB, left, bottom, width, height, 0);
            for (int i = 0; i < blurOffsets.length; i += 2) {
                texture[4] = blurOffsets[i] * offset * sx / width;
                texture[5] = blurOffsets[i + 1] * offset * sy / height;
                int alpha = (int) (255.0 / (i / 2 + 1) + 0.5);
                fill(path, x + w / 2, y + h / 2, fade, withAlpha(0xffffff, alpha), texture);
            }
        }
    }

    public static void scrollbar(double right, double y, double height, double content, double scroll, int color) {
        if (content <= height) return;
        double thumb = Math.max(16, height * (height / content));
        double position = clamp(scroll / (content - height), 0, 1);
        roundedRect(right - 2 - 8, y + (height - thumb) * position, 8, thumb, 4, color);
    }

    public static void searchIcon(float centerX, float centerY, float size, float weight, int color) {
        float radius = size * 0.3f;
        float left = centerX - size / 2;
        float top = centerY - size / 2;
        stroke(left, top, radius * 2, radius * 2, radius, weight, color);
        line(left + radius * 1.55f, top + radius * 1.55f,
                centerX + size / 2, centerY + size / 2, weight, color);
    }

    public static void toggle(double x, double y, double w, double h, double size, double padding, float value,
            int off, int on, int knob) {
        roundedRect(x, y, w, h, h / 2, blend(off, on, value));
        double travel = w - size - padding * 2;
        roundedRect(x + padding + travel * value, y + padding, size, size, size / 2, knob);
    }

    public static float clamp(float value, float min, float max) {
        return value < min ? min : value > max ? max : value;
    }

    public static boolean contains(double mouseX, double mouseY, double x, double y, double width, double height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    public static void scissor(double x, double y, double width, double height, double scale) {
        ScaledResolution resolution = new ScaledResolution(client);
        double scaleX = client.displayWidth / resolution.getScaledWidth_double();
        double scaleY = client.displayHeight / resolution.getScaledHeight_double();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor((int) (x * scale * scaleX),
                (int) (client.displayHeight - (y + height) * scale * scaleY),
                Math.max(0, (int) (width * scale * scaleX)),
                Math.max(0, (int) (height * scale * scaleY)));
    }

    public static void endScissor() {
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }
}

final class ShadowCache extends LinkedHashMap<List<Number>, double[][]> {
    ShadowCache(int capacity, float loadFactor, boolean accessOrder) {
        super(capacity, loadFactor, accessOrder);
    }

    @Override
    protected boolean removeEldestEntry(Map.Entry<List<Number>, double[][]> eldest) {
        return size() > 64;
    }
}
