package opentera.module.pit;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import opentera.render.GuiUtils;
import opentera.render.GuiViewport;
import opentera.render.font.TeraFont;
import opentera.ui.Theme;

public final class LobbySearchScreen extends GuiScreen {
    private static final String STOP_LABEL = "stop searching";
    private static final float BUTTON_HEIGHT = 28;
    private final LobbySearch search;

    public LobbySearchScreen(LobbySearch search) {
        this.search = search;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private float buttonWidth() {
        return TeraFont.sans(11.5f).width(STOP_LABEL) + 34;
    }

    private float buttonTop() {
        return (GuiViewport.height() + 156) / 2 - 24 - BUTTON_HEIGHT;
    }

    private boolean hovered(int mouseX, int mouseY, float width) {
        return GuiUtils.contains(mouseX / GuiViewport.scale(), mouseY / GuiViewport.scale(),
                (GuiViewport.width() - width) / 2, buttonTop(), width, BUTTON_HEIGHT);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        GuiViewport.updateResolution();
        drawDefaultBackground();
        GlStateManager.pushMatrix();
        GlStateManager.scale(GuiViewport.scale(), GuiViewport.scale(), 1);
        float x = (GuiViewport.width() - 360) / 2, y = (GuiViewport.height() - 156) / 2;
        GuiUtils.shadow(x, y, 360, 156, 14, 26, 6, Theme.SHADOW);
        GuiUtils.roundedRect(x, y, 360, 156, 14, Theme.DARK_PANEL);
        GuiUtils.stroke(x, y, 360, 156, 14, 1, Theme.BORDER);
        TeraFont.sansBold(15).drawCentered("lobby search", x + 180, y + 46, Theme.LIGHT_GRAY);
        TeraFont.mono(11).drawCentered(search.status(), x + 180, y + 74, Theme.COUNT);
        float width = buttonWidth();
        float left = (GuiViewport.width() - width) / 2, top = buttonTop();
        boolean hover = hovered(mouseX, mouseY, width);
        GuiUtils.roundedRect(left, top, width, BUTTON_HEIGHT, 8, Theme.accent(hover ? 41 : 20));
        GuiUtils.stroke(left, top, width, BUTTON_HEIGHT, 8, 1, hover ? Theme.accent() : Theme.accent(102));
        TeraFont.sans(11.5f).drawCentered(STOP_LABEL, left + width / 2, top + BUTTON_HEIGHT / 2, Theme.accent());
        GlStateManager.popMatrix();
    }

    @Override
    public void mouseClicked(int mouseX, int mouseY, int button) {
        if (button == 0 && hovered(mouseX, mouseY, buttonWidth())) search.stop();
    }

    @Override
    public void keyTyped(char typedChar, int keyCode) {
        if (keyCode == 1) search.stop();
    }
}
