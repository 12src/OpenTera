package opentera.ui;

import net.minecraft.client.renderer.GlStateManager;
import opentera.config.BooleanOption;
import opentera.config.DoubleOption;
import opentera.config.PositionOption;
import opentera.render.GuiUtils;
import opentera.render.font.TeraFont;

public abstract class Widget {
    private final BooleanOption vanilla;
    private final float fontSize;
    private BooleanOption hideBackground;
    private BooleanOption rounded;
    private BooleanOption textShadow;
    private DoubleOption scale;
    private PositionOption position;

    public Widget() {
        this(null, 0);
    }

    public Widget(BooleanOption vanilla, float fontSize) {
        this.vanilla = vanilla;
        this.fontSize = fontSize;
    }

    public abstract String name();

    public abstract float width();

    public abstract float height();

    public abstract void draw(float x, float y);

    public final PositionOption position() {
        return position;
    }

    public final BooleanOption vanillaOption() {
        return vanilla;
    }

    public final boolean usesVanilla() {
        return vanilla.get();
    }

    public final TeraFont font() {
        return applyShadow(usesVanilla() ? TeraFont.vanilla(fontSize) : TeraFont.mono(fontSize));
    }

    public final TeraFont applyShadow(TeraFont font) {
        return textShadow.get() ? font.withShadow() : font;
    }

    public float scale() {
        float correction = vanilla == null ? 1 : font().vanillaScaleCorrection();
        return correction * (float) (scale.get() * WidgetUtils.globalScale.get());
    }

    public final float scaledWidth() {
        return width() * scale();
    }

    public final float scaledHeight() {
        return height() * scale();
    }

    public final boolean hidesBackground() {
        return hideBackground.get();
    }

    public final void panel(float x, float y, float width, float height) {
        if (hidesBackground()) return;
        float radius = rounded.get() ? 10 : 0;
        GuiUtils.roundedRect(x, y, width, height, radius, Theme.PANEL);
        GuiUtils.stroke(x, y, width, height, radius, 1, Theme.PANEL_BORDER);
    }

    public final void render(float x, float y) {
        float factor = scale();
        if (factor <= 0) return;
        GlStateManager.pushMatrix();
        GlStateManager.scale(factor, factor, 1);
        draw(x / factor, y / factor);
        GlStateManager.popMatrix();
    }

    void configure(BooleanOption hideBackground, BooleanOption rounded, DoubleOption scale, BooleanOption textShadow) {
        this.hideBackground = hideBackground;
        this.rounded = rounded;
        this.scale = scale;
        this.textShadow = textShadow;
    }

    void shareStyle(Widget parent) {
        configure(parent.hideBackground, parent.rounded, parent.scale, parent.textShadow);
    }

    void setPosition(PositionOption position) {
        this.position = position;
    }
}
