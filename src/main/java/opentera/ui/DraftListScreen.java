package opentera.ui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import opentera.config.KeybindOption;
import opentera.render.GuiUtils;
import opentera.render.GuiViewport;
import opentera.render.font.TeraFont;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

public abstract class DraftListScreen<T> extends GuiScreen {
    protected static final float WIDTH = 640;
    protected static final float CHIP_HEIGHT = 30;
    protected static final float REMOVE_SIZE = 22;
    protected static final float BUTTON_HEIGHT = 26;
    private static final float TOP = 110;
    private static final float GAP = 12;
    private static final int SUBTLE_TEXT = 0x8cffffff;
    private static final int REMOVE_COLOR = 0xffff5d6c;
    protected final List<T> drafts = new ArrayList<>();
    private final KeyCapture capture = new KeyCapture();
    protected float scroll;

    protected abstract String title();

    protected abstract String summary();

    protected abstract String addLabel();

    protected abstract void addDraft();

    protected abstract String hint();

    protected int hintColor() {
        return Theme.COUNT;
    }

    protected abstract List<Integer> keys(T draft);

    protected abstract void setKeys(T draft, List<Integer> keys);

    protected abstract float draftHeight(T draft);

    protected abstract void drawDraft(T draft, float y, double mouseX, double mouseY);

    protected abstract boolean clickDraft(T draft, float y, double mouseX, double mouseY);

    protected List<TeraTextField> fields(T draft) {
        return Collections.emptyList();
    }

    public void clearFocus() {
        for (T draft : drafts) {
            for (TeraTextField field : fields(draft)) field.setFocused(false);
        }
    }

    public void typeInField(char typedChar, int keyCode) {
        for (T draft : drafts) {
            for (TeraTextField field : fields(draft)) {
                if (field.isFocused() && field.textboxKeyTyped(typedChar, keyCode)) return;
            }
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    protected static float left() {
        return (GuiViewport.width() - WIDTH) / 2;
    }

    protected static float viewportHeight() {
        return GuiViewport.height() - TOP - 90;
    }

    protected static float buttonWidth(String label) {
        return TeraFont.sans(11.5f).width(label) + 24;
    }

    private float contentHeight() {
        float height = 0;
        for (T draft : drafts) height += draftHeight(draft) + GAP;
        return height;
    }

    protected void clampScroll() {
        scroll = GuiUtils.clamp(scroll, 0, Math.max(0, contentHeight() - viewportHeight()));
    }

    protected void captureKey(T draft) {
        capture.start(draft, keys -> setKeys(draft, keys));
    }

    protected String keyText(T draft) {
        if (capture.isCapturing(draft)) return capture.getDisplayText();
        List<Integer> chord = keys(draft);
        return chord.isEmpty() ? "—" : KeybindOption.format(chord, false);
    }

    protected float chipWidth(T draft) {
        return GuiUtils.clamp(TeraFont.mono(11.5f).width(keyText(draft)) + 30, 62, 200);
    }

    @Override
    public void onGuiClosed() {
        capture.finish();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        capture.update();
        GuiViewport.updateResolution();
        drawDefaultBackground();
        float scale = GuiViewport.scale();
        double x = mouseX / scale;
        double y = mouseY / scale;
        GlStateManager.pushMatrix();
        GlStateManager.scale(scale, scale, 1);
        drawHeader(x, y);
        drawList(x, y);
        TeraFont.mono(11).drawCentered(hint(), GuiViewport.width() / 2, GuiViewport.height() - 60, hintColor());
        GlStateManager.popMatrix();
    }

    private void drawHeader(double mouseX, double mouseY) {
        float x = left();
        TeraFont heading = TeraFont.sansBold(15);
        heading.drawMiddle(title(), x, 74, Theme.LIGHT_GRAY);
        TeraFont.mono(10).drawMiddle(summary(), x + heading.width(title()) + 14, 74, Theme.COUNT);
        float width = buttonWidth(addLabel());
        drawButton(addLabel(), x + WIDTH - width, 61, width, mouseX, mouseY, true);
    }

    protected void drawButton(String label, float x, float y, float width, double mouseX, double mouseY, boolean primary) {
        boolean hover = GuiUtils.contains(mouseX, mouseY, x, y, width, BUTTON_HEIGHT);
        int fill = primary ? Theme.accent(hover ? 41 : 20) : hover ? Theme.CONTROL_HOVER : Theme.ROW_HOVER;
        int border = primary ? (hover ? Theme.accent() : Theme.accent(102)) : Theme.SUBTLE_BORDER;
        GuiUtils.roundedRect(x, y, width, BUTTON_HEIGHT, 8, fill);
        GuiUtils.stroke(x, y, width, BUTTON_HEIGHT, 8, 1, border);
        TeraFont.sans(11.5f).drawCentered(label, x + width / 2, y + 13, primary ? Theme.accent() : SUBTLE_TEXT);
    }

    private void drawList(double mouseX, double mouseY) {
        float x = left();
        float height = viewportHeight();
        clampScroll();
        if (!GuiUtils.contains(mouseX, mouseY, x, TOP, WIDTH, height)) {
            mouseX = mouseY = -1000000;
        }
        GuiUtils.scissor(x, TOP, WIDTH, height, GuiViewport.scale());
        float y = TOP - scroll;
        for (T draft : drafts) {
            float size = draftHeight(draft);
            if (y + size >= TOP && y <= TOP + height) drawDraft(draft, y, mouseX, mouseY);
            y += size + GAP;
        }
        GuiUtils.endScissor();
        GuiUtils.scrollbar(x + WIDTH, TOP, height, contentHeight(), scroll, Theme.SCROLLBAR);
    }

    protected void drawChip(T draft, float x, float y, double mouseX, double mouseY) {
        boolean active = capture.isCapturing(draft);
        float width = chipWidth(draft);
        boolean hover = !active && GuiUtils.contains(mouseX, mouseY, x, y, width, CHIP_HEIGHT);
        GuiUtils.roundedRect(x, y, width, CHIP_HEIGHT, 8, hover ? Theme.CONTROL_HOVER : 0x0dffffff);
        if (active) GuiUtils.stroke(x - 3, y - 3, width + 6, CHIP_HEIGHT + 6, 11, 3, Theme.accent(46));
        GuiUtils.stroke(x, y, width, CHIP_HEIGHT, 8, 1, active ? Theme.accent() : Theme.BORDER);
        TeraFont font = TeraFont.mono(11.5f);
        font.drawCentered(font.ellipsize(keyText(draft), width - 10), x + width / 2, y + 15,
                active ? Theme.accent() : 0xffe9edf3);
    }

    protected void drawRemove(float x, float y, double mouseX, double mouseY) {
        boolean hover = GuiUtils.contains(mouseX, mouseY, x, y, REMOVE_SIZE, REMOVE_SIZE);
        int color = hover ? REMOVE_COLOR : SUBTLE_TEXT;
        GuiUtils.roundedRect(x, y, REMOVE_SIZE, REMOVE_SIZE, 6,
                hover ? GuiUtils.withAlpha(REMOVE_COLOR, 51) : Theme.ROW_HOVER);
        GuiUtils.stroke(x, y, REMOVE_SIZE, REMOVE_SIZE, 6, 1,
                hover ? GuiUtils.withAlpha(REMOVE_COLOR, 204) : Theme.SUBTLE_BORDER);
        GuiUtils.line(x + 7, y + 7, x + REMOVE_SIZE - 7, y + REMOVE_SIZE - 7, 1.5, color);
        GuiUtils.line(x + REMOVE_SIZE - 7, y + 7, x + 7, y + REMOVE_SIZE - 7, 1.5, color);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (capture.mouseClicked(button) || button != 0) return;
        double x = mouseX / GuiViewport.scale();
        double y = mouseY / GuiViewport.scale();
        clampScroll();
        capture.finish();
        clearFocus();
        float width = buttonWidth(addLabel());
        if (GuiUtils.contains(x, y, left() + WIDTH - width, 61, width, BUTTON_HEIGHT)) {
            addDraft();
            return;
        }
        if (!GuiUtils.contains(x, y, left(), TOP, WIDTH, viewportHeight())) return;
        float top = TOP - scroll;
        for (T draft : drafts) {
            if (clickDraft(draft, top, x, y)) return;
            top += draftHeight(draft) + GAP;
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int delta = Mouse.getEventDWheel();
        if (delta != 0) scroll -= Integer.signum(delta) * Theme.SCROLL_STEP;
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (capture.keyTyped(keyCode)) return;
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(null);
            return;
        }
        typeInField(typedChar, keyCode);
    }
}
