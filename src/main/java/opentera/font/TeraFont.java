package opentera.font;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumChatFormatting;
import opentera.ui.ClickGuiState;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

public final class TeraFont {
    private static final Logger LOGGER = LogManager.getLogger(TeraFont.class);
    private static final FloatBuffer matrix = BufferUtils.createFloatBuffer(16);
    private static final Map<String, TeraFont> instances = new HashMap<>();
    private static final Map<FontFace, Font> fonts = new HashMap<>();
    private static final int[] COLORS = {
            0x000000, 0x0000aa, 0x00aa00, 0x00aaaa, 0xaa0000, 0xaa00aa, 0xffaa00, 0xaaaaaa,
            0x555555, 0x5555ff, 0x55ff55, 0x55ffff, 0xff5555, 0xff55ff, 0xffff55, 0xffffff
    };

    private final float size;
    private final FontFace face;
    private final boolean bold;
    private final boolean shadow;
    private final Map<Character, Glyph> glyphs = new HashMap<>();
    private DynamicTexture texture;
    private float ascent;
    private float descent;
    private float spaceWidth;
    private boolean vanilla;

    public static TeraFont sans(float size) {
        return bundled(FontFace.SANS, size, false);
    }

    public static TeraFont sansBold(float size) {
        return bundled(FontFace.SANS_BOLD, size, false);
    }

    public static TeraFont mono(float size) {
        return bundled(FontFace.MONO, size, false);
    }

    public static TeraFont monoBold(float size) {
        return bundled(FontFace.MONO_BOLD, size, false);
    }

    public static TeraFont vanilla(float size) {
        return vanilla(size, false, false);
    }

    private static TeraFont vanilla(float size, boolean bold, boolean shadow) {
        String key = (bold ? "VANILLA_BOLD/" : "VANILLA/") + size + shadow;
        TeraFont font = instances.get(key);
        if (font == null) {
            font = new TeraFont(size, bold, shadow);
            instances.put(key, font);
        }
        return font;
    }

    private static TeraFont bundled(FontFace face, float size, boolean shadow) {
        String key = face.name() + '/' + size + shadow;
        TeraFont font = instances.get(key);
        if (font == null) {
            font = new TeraFont(face, size, shadow);
            instances.put(key, font);
        }
        return font;
    }

    private TeraFont(float size, boolean bold, boolean shadow) {
        this.size = size;
        this.face = null;
        this.bold = bold;
        this.shadow = shadow;
        vanilla = true;
    }

    private TeraFont(FontFace face, float size, boolean shadow) {
        this.size = size;
        this.face = face;
        this.bold = face.bold == face;
        this.shadow = shadow;
        try {
            createAtlas(load(face).deriveFont(Font.PLAIN, size * 2));
        } catch (Exception ex) {
            LOGGER.warn("Failed to load bundled font {}, falling back to the vanilla font", face.filename, ex);
            vanilla = true;
        }
    }

    private TeraFont bold() {
        if (bold) return this;
        return face == null ? vanilla(size, true, shadow) : bundled(face.bold, size, shadow);
    }

    public TeraFont withShadow() {
        if (shadow) return this;
        return face == null ? vanilla(size, bold, true) : bundled(face, size, true);
    }

    private static Font load(FontFace face) throws Exception {
        Font font = fonts.get(face);
        if (font != null) return font;
        String path = "/assets/tera/fonts/" + face.filename;
        try (InputStream stream = TeraFont.class.getResourceAsStream(path)) {
            if (stream == null) throw new FileNotFoundException(path);
            font = Font.createFont(Font.TRUETYPE_FONT, stream);
        }
        fonts.put(face, font);
        return font;
    }

    private void createAtlas(Font font) {
        StringBuilder chars = new StringBuilder();
        for (char c = 32; c < 127; c++) chars.append(c);
        chars.append("→←↑↓↗↘↙↖·▸⌘—…");

        Graphics2D probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
        probe.setFont(font);
        FontMetrics metrics = probe.getFontMetrics();
        int rowHeight = metrics.getAscent() + metrics.getDescent() + 4;
        int width = 512;
        int x = 0;
        int rows = 1;
        for (int i = 0; i < chars.length(); i++) {
            int cell = metrics.charWidth(chars.charAt(i)) + 4;
            if (x + cell > width) {
                x = 0;
                rows++;
            }
            x += cell;
        }
        probe.dispose();

        int height = rows * rowHeight;
        BufferedImage atlas = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = atlas.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setFont(font);
        g.setColor(Color.WHITE);
        x = 0;
        int y = 0;
        for (int i = 0; i < chars.length(); i++) {
            char c = chars.charAt(i);
            if (!font.canDisplay(c)) continue;
            int advance = metrics.charWidth(c);
            int cell = advance + 4;
            if (x + cell > width) {
                x = 0;
                y += rowHeight;
            }
            g.drawString(String.valueOf(c), x + 2, y + 2 + metrics.getAscent());
            // Sample inside each cell to keep linear filtering out of the neighboring glyph.
            glyphs.put(c, new Glyph((x + 0.5f) / width, (y + 0.5f) / height,
                    (x + cell - 0.5f) / width, (y + rowHeight - 0.5f) / height,
                    cell / 2f, rowHeight / 2f, advance / 2f));
            x += cell;
        }
        g.dispose();

        ascent = metrics.getAscent() / 2f;
        descent = metrics.getDescent() / 2f;
        Glyph space = glyphs.get(' ');
        spaceWidth = space == null ? size / 3 : space.advance();
        texture = new DynamicTexture(atlas);
        GlStateManager.bindTexture(texture.getGlTextureId());
        texture.setBlurMipmapDirect(true, false);
    }

    public float height() {
        return vanilla ? size * 1.4f : ascent + descent;
    }

    public float vanillaScaleCorrection() {
        return vanilla ? 9f / ClickGuiState.scale / height() : 1;
    }

    public float width(String text) {
        if (text == null || text.isEmpty()) return 0;
        return layout(text, 0, 0, 0, false);
    }

    private float advance(char c) {
        Glyph glyph = glyphs.get(c);
        return glyph == null ? spaceWidth : glyph.advance();
    }

    private float plainWidth(String text) {
        if (vanilla) {
            return Minecraft.getMinecraft().fontRendererObj.getStringWidth(vanillaText(text)) * vanillaScale();
        }
        float width = 0;
        for (int i = 0; i < text.length(); i++) width += advance(text.charAt(i));
        return width;
    }

    private float layout(String text, double x, double y, int baseColor, boolean draw) {
        float cursor = (float) x;
        int color = baseColor;
        boolean useBold = bold;
        int start = 0;
        for (int i = 0; i < text.length() - 1; i++) {
            if (text.charAt(i) != '§') continue;
            char code = Character.toLowerCase(text.charAt(i + 1));
            int index = "0123456789abcdef".indexOf(code);
            if (index < 0 && "klmnor".indexOf(code) < 0) continue;
            cursor = run(text.substring(start, i), cursor, y, color, useBold, draw);
            start = i + 2;
            i++;
            if (code == 'l') {
                useBold = true;
            } else if (index >= 0 || code == 'r') {
                color = index < 0 ? baseColor : (baseColor & 0xff000000) | COLORS[index];
                useBold = bold;
            }
        }
        return run(text.substring(start), cursor, y, color, useBold, draw);
    }

    private float run(String text, float x, double y, int color, boolean useBold, boolean draw) {
        if (text.isEmpty()) return x;
        TeraFont font = useBold ? bold() : this;
        if (!draw) return x + font.plainWidth(text);
        if (font.vanilla) return font.drawVanilla(text, x, y, color);
        if (font.shadow) {
            float offset = font.vanillaScale();
            font.drawGlyphs(text, (double) x + offset, y + offset,
                    ((color & 0xfcfcfc) >> 2) | (color & 0xff000000));
        }
        return font.drawGlyphs(text, x, y, color);
    }

    private static void snapToPixel() {
        matrix.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, matrix);
        float sx = matrix.get(0);
        float sy = matrix.get(5);
        if (sx == 0 || sy == 0) return;
        float x = matrix.get(12);
        float y = matrix.get(13);
        GlStateManager.translate((Math.round(x) - x) / sx, (Math.round(y) - y) / sy, 0);
    }

    private String vanillaText(String text) {
        return bold ? EnumChatFormatting.BOLD + text : text;
    }

    private float vanillaScale() {
        return height() / 9;
    }

    private float drawVanilla(String text, double x, double y, int color) {
        float scale = vanillaScale();
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(x, y + scale, 0);
            GlStateManager.scale(scale, scale, 1);
            snapToPixel();
            Minecraft.getMinecraft().fontRendererObj.drawString(vanillaText(text), 0, 0, color, shadow);
        } finally {
            GlStateManager.popMatrix();
            GlStateManager.color(1, 1, 1, 1);
        }
        return (float) x + width(text);
    }

    private float drawGlyphs(String text, double x, double y, int color) {
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
        GlStateManager.disableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.bindTexture(texture.getGlTextureId());
        GlStateManager.color((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f,
                (color & 255) / 255f, (color >>> 24) / 255f);
        Tessellator tess = Tessellator.getInstance();
        WorldRenderer buffer = tess.getWorldRenderer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        double top = y - 1;
        for (int i = 0; i < text.length(); i++) {
            Glyph glyph = glyphs.get(text.charAt(i));
            if (glyph == null) {
                x += spaceWidth;
                continue;
            }
            double left = x - 1;
            double right = left + glyph.width();
            double bottom = top + glyph.height();
            buffer.pos(left, bottom, 0).tex(glyph.u0(), glyph.v1()).endVertex();
            buffer.pos(right, bottom, 0).tex(glyph.u1(), glyph.v1()).endVertex();
            buffer.pos(right, top, 0).tex(glyph.u1(), glyph.v0()).endVertex();
            buffer.pos(left, top, 0).tex(glyph.u0(), glyph.v0()).endVertex();
            x += glyph.advance();
        }
        tess.draw();
        GlStateManager.enableAlpha();
        GlStateManager.disableBlend();
        GlStateManager.color(1, 1, 1, 1);
        return (float) x;
    }

    public float draw(String text, double x, double y, int color) {
        if (text == null || text.isEmpty()) return (float) x;
        return layout(text, x, y, color, true);
    }

    public float drawMiddle(String text, double x, double centerY, int color) {
        return draw(text, x, centerY - height() / 2, color);
    }

    public float drawRight(String text, double right, double centerY, int color) {
        return draw(text, right - width(text), centerY - height() / 2, color);
    }

    public float drawCentered(String text, double centerX, double centerY, int color) {
        return draw(text, centerX - width(text) / 2, centerY - height() / 2, color);
    }

    public String ellipsize(String text, double maxWidth) {
        if (text == null || text.isEmpty() || width(text) <= maxWidth) return text;
        float dots = width("…");
        float used = 0;
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            float next = vanilla ? width(String.valueOf(c)) : advance(c);
            if (used + next + dots > maxWidth) break;
            result.append(c);
            used += next;
        }
        return result.append('…').toString();
    }

    public List<String> wrap(String text, double maxWidth) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty()) return lines;
        String line = "";
        for (String word : text.split(" ")) {
            String next = line.isEmpty() ? word : line + " " + word;
            if (width(next) > maxWidth && !line.isEmpty()) {
                lines.add(line);
                line = word;
            } else {
                line = next;
            }
        }
        if (!line.isEmpty()) lines.add(line);
        return lines;
    }
}

enum FontFace {
    SANS("Manrope-Medium.ttf"),
    SANS_BOLD("Manrope-Bold.ttf"),
    MONO("JetBrainsMono-Regular.ttf"),
    MONO_BOLD("JetBrainsMono-Bold.ttf");

    static {
        SANS.bold = SANS_BOLD;
        SANS_BOLD.bold = SANS_BOLD;
        MONO.bold = MONO_BOLD;
        MONO_BOLD.bold = MONO_BOLD;
    }

    final String filename;
    FontFace bold;

    FontFace(String filename) {
        this.filename = filename;
    }
}
