package opentera.ui;

import net.minecraft.client.renderer.GlStateManager;
import opentera.render.GuiUtils;
import opentera.render.GuiViewport;
import org.lwjgl.input.Mouse;

public abstract class GuiWindow {
    private static final float MIN_VISIBLE_HEIGHT = 44;
    private static final float SCROLL_MILLIS = 80;

    protected float x;
    protected float y;
    protected float width;
    protected float height;
    protected int zIndex;
    protected float scroll;
    protected boolean dragging;
    private float targetScroll;
    private float dragOffsetX;
    private float dragOffsetY;

    final void place(float x, float y, float width) {
        this.x = x;
        this.y = y;
        this.width = width;
    }

    public void bringToFront() {
        zIndex = ++ClickGuiState.topZ;
    }

    public int getZIndex() {
        return zIndex;
    }

    protected float getScale() {
        return 1;
    }

    private double localX(double mouseX) {
        return x + (mouseX - x) / getScale();
    }

    private double localY(double mouseY) {
        return y + (mouseY - y) / getScale();
    }

    final float screenX(double localX) {
        return (float) (x + (localX - x) * getScale());
    }

    final float screenY(double localY) {
        return (float) (y + (localY - y) * getScale());
    }

    public boolean contains(double mouseX, double mouseY) {
        return GuiUtils.contains(mouseX, mouseY, x, y, width * getScale(), height * getScale());
    }

    public final boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!contains(mouseX, mouseY)) return false;
        bringToFront();
        double localX = localX(mouseX);
        double localY = localY(mouseY);
        if (button == 0 && isDragRegion(localX, localY) && !isControl(localX, localY)) {
            dragging = true;
            dragOffsetX = (float) (mouseX - x);
            dragOffsetY = (float) (mouseY - y);
            return true;
        }
        handleClick(localX, localY, button);
        return true;
    }

    public final void draw(double mouseX, double mouseY) {
        float scale = getScale();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(scale, scale, 1);
        GlStateManager.translate(-x, -y, 0);
        drawContents(localX(mouseX), localY(mouseY));
        GlStateManager.popMatrix();
    }

    protected final void scissor(float left, float top, float width, float height) {
        float scale = getScale();
        GuiUtils.scissor(x + (left - x) * scale, y + (top - y) * scale,
                width * scale, height * scale, GuiViewport.scale());
    }

    public final void updateDrag(double mouseX, double mouseY) {
        if (!dragging) return;
        if (!Mouse.isButtonDown(0)) {
            dragging = false;
            return;
        }
        x = (float) (mouseX - dragOffsetX);
        y = (float) (mouseY - dragOffsetY);
        clampToScreen();
    }

    public final void release() {
        dragging = false;
    }

    public final void clampToScreen() {
        float margin = 8;
        x = GuiUtils.clamp(x, margin, Math.max(margin, GuiViewport.width() - width * getScale() - margin));
        y = GuiUtils.clamp(y, margin, Math.max(margin, GuiViewport.height() - MIN_VISIBLE_HEIGHT));
    }

    public final void scroll(int direction) {
        targetScroll -= direction * Theme.SCROLL_STEP;
    }

    protected final void resetScroll() {
        scroll = 0;
        targetScroll = 0;
    }

    protected final void updateScroll(float contentHeight, float viewHeight) {
        targetScroll = GuiUtils.clamp(targetScroll, 0, Math.max(0, contentHeight - viewHeight));
        float amount = 1 - (float) Math.exp(-ClickGuiState.getDeltaMillis() / SCROLL_MILLIS);
        scroll += (targetScroll - scroll) * amount;
        if (Math.abs(targetScroll - scroll) < 0.25f) scroll = targetScroll;
    }

    protected abstract void drawContents(double mouseX, double mouseY);

    protected abstract boolean isDragRegion(double mouseX, double mouseY);

    protected abstract boolean isControl(double mouseX, double mouseY);

    protected abstract void handleClick(double mouseX, double mouseY, int button);
}
