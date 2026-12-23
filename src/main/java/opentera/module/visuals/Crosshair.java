package opentera.module.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.GuiIngameForge;
import opentera.config.BooleanOption;
import opentera.config.ColorOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.config.StringOption;
import opentera.event.EventBus;
import opentera.event.render.RenderHudEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.render.GuiUtils;

public class Crosshair implements Module {
    private static final int[] COLORS = {
            0xFFFFFF, 0x00FF00, 0x7FFF00, 0xDFFF00, 0xFFFF00, 0x00FFFF, 0xFF00FF, 0xFF0000
    };
    private final Lines inner = new Lines();
    private final Lines outer = new Lines();
    private BooleanOption showHitColor;
    private ColorOption hitColor;
    private int colorIndex;
    private int customColor;
    private boolean dot;
    private double dotAlpha;
    private double dotSize;
    private boolean outline;
    private double outlineAlpha;
    private double outlineWidth;
    private boolean movementError;

    @Override
    public String getName() {
        return "Crosshair";
    }

    @Override
    public Category getCategory() {
        return Category.VISUALS;
    }

    @Override
    public String getDescription() {
        return "Replaces the crosshair with the one a Valorant crosshair code describes";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup group = config.getOrCreateGroup("General");
        StringOption code = group.addString("Crosshair Code", "0;P;1b;0", "Valorant crosshair code the crosshair is built from");
        showHitColor = group.addBoolean("Show Hit Color", true, "Whether the inner lines change colour while a player is under the crosshair");
        hitColor = group.addColor("Hit Color", 0xFFFF4040, "Colour the inner lines take while a player is under the crosshair");
        code.observe(this::parse);
        parse(code.get());
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        GuiIngameForge.renderCrosshairs = false;
        EventBus.CLIENT.register(this, RenderHudEvent.class, this::onRender);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
        GuiIngameForge.renderCrosshairs = true;
    }

    private void parse(String code) {
        colorIndex = 0;
        customColor = 0xFFFFFF;
        dot = false;
        dotAlpha = 1;
        dotSize = 2;
        outline = true;
        outlineAlpha = 0.5;
        outlineWidth = 1;
        movementError = false;
        inner.reset(0.8, 6, 3);
        outer.reset(0.35, 2, 10);
        if (code == null) return;
        String[] parts = code.split(";");
        int i = 0;
        while (i < parts.length && !parts[i].equals("P")) i++;
        for (i++; i + 1 < parts.length; i += 2) {
            String key = parts[i];
            if (key.equals("A") || key.equals("S") || key.equals("NAME")) break;
            apply(key, parts[i + 1]);
        }
    }

    private void apply(String key, String value) {
        if (key.length() == 2 && (key.startsWith("0") || key.startsWith("1"))) {
            Lines lines = key.startsWith("0") ? inner : outer;
            lines.apply(key.charAt(1), value);
            return;
        }
        switch (key) {
            case "a": dotAlpha = number(value, dotAlpha); break;
            case "c": colorIndex = (int) number(value, colorIndex); break;
            case "d": dot = flag(value); break;
            case "h": outline = flag(value); break;
            case "m": movementError = flag(value); break;
            case "o": outlineAlpha = number(value, outlineAlpha); break;
            case "t": outlineWidth = number(value, outlineWidth); break;
            case "u":
                if (value.length() < 6) break;
                try {
                    customColor = Integer.parseInt(value.substring(0, 6), 16);
                } catch (NumberFormatException invalid) {
                    return;
                }
                break;
            case "z": dotSize = number(value, dotSize); break;
        }
    }

    private static boolean flag(String value) {
        return number(value, 0) != 0;
    }

    private static double number(String value, double fallback) {
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException invalid) {
            return fallback;
        }
    }

    private static int color(int rgb, double alpha) {
        return GuiUtils.withAlpha(rgb, (int) (GuiUtils.clamp(alpha, 0, 1) * 255 + 0.5));
    }

    private void drawPart(double x, double y, double w, double h, int color) {
        if (outline && outlineWidth > 0) {
            double size = outlineWidth;
            int edge = color(0, outlineAlpha);
            GuiUtils.rect(x - size, y - size, size, h + 2 * size, edge);
            GuiUtils.rect(x + w, y - size, size, h + 2 * size, edge);
            GuiUtils.rect(x, y - size, w, size, edge);
            GuiUtils.rect(x, y + h, w, size, edge);
        }
        GuiUtils.rect(x, y, w, h, color);
    }

    private void drawLines(Lines lines, int color) {
        if (!lines.enabled || lines.thickness <= 0) return;
        double gap = lines.offset + (lines.firingError && !movementError ? 4 : 0);
        double vertical = lines.separateVertical ? lines.verticalLength : lines.length;
        double width = lines.thickness;
        drawPart(-gap - lines.length, -width / 2, lines.length, width, color);
        drawPart(gap, -width / 2, lines.length, width, color);
        drawPart(-width / 2, -gap - vertical, width, vertical, color);
        drawPart(-width / 2, gap, width, vertical, color);
    }

    public void onRender(RenderHudEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings.thirdPersonView != 0) return;
        ScaledResolution resolution = new ScaledResolution(mc);
        double scale = mc.displayWidth / resolution.getScaledWidth_double();
        if (scale <= 0) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(resolution.getScaledWidth_double() / 2, resolution.getScaledHeight_double() / 2, 0);
        GlStateManager.scale(1 / scale, 1 / scale, 1);
        int base = colorIndex >= 0 && colorIndex < COLORS.length ? COLORS[colorIndex] : customColor;
        MovingObjectPosition target = mc.objectMouseOver;
        boolean hit = showHitColor.get() && target != null && target.entityHit instanceof EntityPlayer;
        drawLines(outer, color(base, outer.alpha));
        drawLines(inner, hit ? hitColor.get() : color(base, inner.alpha));
        if (dot && dotSize > 0) {
            drawPart(-dotSize / 2, -dotSize / 2, dotSize, dotSize, hit ? hitColor.get() : color(base, dotAlpha));
        }
        GlStateManager.popMatrix();
    }

    private static final class Lines {
        private boolean enabled;
        private boolean firingError;
        private boolean separateVertical;
        private double length;
        private double offset;
        private double alpha;
        private double thickness;
        private double verticalLength;

        private void reset(double alpha, double length, double offset) {
            enabled = true;
            firingError = true;
            separateVertical = false;
            this.length = length;
            this.offset = offset;
            this.alpha = alpha;
            thickness = 2;
            verticalLength = length;
        }

        private void apply(char key, String value) {
            switch (key) {
                case 'a': alpha = number(value, alpha); break;
                case 'b': enabled = flag(value); break;
                case 'f': firingError = flag(value); break;
                case 'g': separateVertical = flag(value); break;
                case 'l': length = number(value, length); break;
                case 'o': offset = number(value, offset); break;
                case 't': thickness = number(value, thickness); break;
                case 'v': verticalLength = number(value, verticalLength); break;
            }
        }
    }
}
