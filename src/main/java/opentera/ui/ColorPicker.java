package opentera.ui;

import java.awt.Color;
import opentera.config.ColorOption;
import opentera.render.GuiUtils;
import opentera.render.GuiViewport;
import opentera.render.font.TeraFont;
import org.lwjgl.input.Keyboard;

public class ColorPicker {
    private static final float PADDING = 12;
    private static final float SQUARE = 120;
    private static final float BAR = 14;
    private static final float GAP = 10;
    private static final float INPUT_HEIGHT = 30;
    static final float WIDTH = 192;
    static final float HEIGHT = 184;

    private final ColorOption option;
    private final TeraTextField hex;
    private final float x;
    private final float y;
    private float hue;
    private float saturation;
    private float brightness;
    private int alpha;
    private DragTarget target = DragTarget.NONE;

    public ColorPicker(ColorOption option, float x, float y) {
        this.option = option;
        this.x = GuiUtils.clamp(x, 8, Math.max(8, GuiViewport.width() - WIDTH - 8));
        this.y = GuiUtils.clamp(y, 8, Math.max(8, GuiViewport.height() - HEIGHT - 8));
        int color = option.get();
        readColor(color);
        hex = new TeraTextField(TeraFont.mono(11.5f), 9);
        hex.setText(ColorOption.toHex(color));
    }

    private void readColor(int color) {
        alpha = color >>> 24;
        float[] hsb = Color.RGBtoHSB(color >> 16 & 255, color >> 8 & 255, color & 255, null);
        // Grays have no hue. Keep the user's last hue for the next saturation drag.
        if (hsb[1] > 0 && hsb[2] > 0) hue = hsb[0] * 360;
        saturation = hsb[1];
        brightness = hsb[2];
    }

    private void applyColor(int color) {
        readColor(color);
        if (option.get() != color) option.set(color);
    }

    private int rgb() {
        return Color.HSBtoRGB(hue / 360, saturation, brightness) & 0xffffff;
    }

    private float squareX() {
        return x + PADDING;
    }

    private float squareY() {
        return y + PADDING;
    }

    private float hueX() {
        return squareX() + SQUARE + GAP;
    }

    private float alphaX() {
        return hueX() + BAR + GAP;
    }

    public boolean contains(double mouseX, double mouseY) {
        return GuiUtils.contains(mouseX, mouseY, x, y, WIDTH, HEIGHT);
    }

    public void draw(double mouseX, double mouseY) {
        updateDrag(mouseX, mouseY);
        GuiUtils.shadow(x, y, WIDTH, HEIGHT, 12, 100, 44, GuiUtils.withAlpha(Theme.SHADOW, 184));
        GuiUtils.roundedRect(x, y, WIDTH, HEIGHT, 12, Theme.DARK_PANEL);
        GuiUtils.stroke(x, y, WIDTH, HEIGHT, 12, 1, Theme.BORDER);
        drawSquare();
        drawHue();
        drawAlpha();
        drawHex();
    }

    private void drawSquare() {
        float left = squareX();
        float top = squareY();
        GuiUtils.rect(left, top, SQUARE, SQUARE, Color.HSBtoRGB(hue / 360, 1, 1));
        GuiUtils.gradient(left, top, SQUARE, SQUARE, -1, 0xffffff, 0xffffff, -1);
        GuiUtils.gradient(left, top, SQUARE, SQUARE, 0, 0, 0xff000000, 0xff000000);
        GuiUtils.stroke(left, top, SQUARE, SQUARE, 0, 1, Theme.STRONG_BORDER);
        float cx = left + saturation * SQUARE;
        float cy = top + (1 - brightness) * SQUARE;
        GuiUtils.stroke(cx - 5, cy - 5, 10, 10, 5, 1.5, 0xff000000);
        GuiUtils.stroke(cx - 4, cy - 4, 8, 8, 4, 1.5, -1);
    }

    private void drawHue() {
        float left = hueX();
        float top = squareY();
        float step = SQUARE / 6;
        for (int i = 0; i < 6; i++) {
            int start = Color.HSBtoRGB(i / 6f, 1, 1);
            int end = Color.HSBtoRGB((i + 1) / 6f, 1, 1);
            GuiUtils.gradient(left, top + i * step, BAR, step, start, start, end, end);
        }
        drawBarMarker(left, top + hue / 360 * SQUARE);
    }

    private void drawAlpha() {
        float left = alphaX();
        float top = squareY();
        for (int row = 0; row * 5 < SQUARE; row++) {
            for (int col = 0; col * 5 < BAR; col++) {
                GuiUtils.rect(left + col * 5, top + row * 5, Math.min(5, BAR - col * 5),
                        Math.min(5, SQUARE - row * 5), (row + col) % 2 == 0 ? 0xff3a3a3a : 0xff5a5a5a);
            }
        }
        int rgb = rgb();
        int opaque = 0xff000000 | rgb;
        GuiUtils.gradient(left, top, BAR, SQUARE, opaque, opaque, rgb, rgb);
        drawBarMarker(left, top + (1 - alpha / 255f) * SQUARE);
    }

    private void drawBarMarker(float left, float markerY) {
        GuiUtils.stroke(left, squareY(), BAR, SQUARE, 0, 1, Theme.STRONG_BORDER);
        GuiUtils.rect(left - 2, markerY - 1.5f, BAR + 4, 3, -1);
    }

    private void drawHex() {
        float left = x + PADDING;
        float top = squareY() + SQUARE + GAP;
        float width = WIDTH - 2 * PADDING;
        GuiUtils.roundedRect(left, top, width, INPUT_HEIGHT, 8, Theme.INPUT_BACKGROUND);
        GuiUtils.stroke(left, top, width, INPUT_HEIGHT, 8, 1, hex.isFocused() ? Theme.accent(128) : Theme.INPUT_BORDER);
        hex.setBounds(left + 10, top, width - 20, INPUT_HEIGHT);
        hex.drawTextBox();
    }

    private void updateDrag(double mouseX, double mouseY) {
        double fraction = GuiUtils.clamp((mouseY - squareY()) / SQUARE, 0, 1);
        switch (target) {
            case SQUARE:
                saturation = (float) GuiUtils.clamp((mouseX - squareX()) / SQUARE, 0, 1);
                brightness = 1 - (float) fraction;
                break;
            case HUE:
                hue = (float) fraction * 360;
                break;
            case ALPHA:
                alpha = (int) ((1 - fraction) * 255 + 0.5);
                break;
            default:
                return;
        }
        int color = alpha << 24 | rgb();
        if (option.get() != color) option.set(color);
        if (!hex.isFocused()) hex.setText(ColorOption.toHex(color));
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!contains(mouseX, mouseY)) return false;
        if (button != 0) return true;
        if (GuiUtils.contains(mouseX, mouseY, squareX(), squareY(), SQUARE, SQUARE)) target = DragTarget.SQUARE;
        else if (GuiUtils.contains(mouseX, mouseY, hueX(), squareY(), BAR, SQUARE)) target = DragTarget.HUE;
        else if (GuiUtils.contains(mouseX, mouseY, alphaX(), squareY(), BAR, SQUARE)) target = DragTarget.ALPHA;
        else target = DragTarget.NONE;
        hex.click(mouseX, mouseY, button);
        updateDrag(mouseX, mouseY);
        return true;
    }

    public void release() {
        target = DragTarget.NONE;
    }

    public boolean keyTyped(char typedChar, int keyCode) {
        if (!hex.isFocused()) return false;
        if (keyCode == Keyboard.KEY_RETURN) {
            commit();
            hex.setFocused(false);
            return true;
        }
        if (!hex.textboxKeyTyped(typedChar, keyCode)) return false;
        int color = ColorOption.parseHex(hex.getText(), Integer.MIN_VALUE);
        if (color != Integer.MIN_VALUE) applyColor(color);
        return true;
    }

    public void commit() {
        applyColor(ColorOption.parseHex(hex.getText(), option.get()));
        hex.setText(ColorOption.toHex(option.get()));
    }
}

enum DragTarget {
    NONE, SQUARE, HUE, ALPHA
}
