package opentera.ui;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import opentera.font.TeraFont;
import opentera.module.pit.LobbySearch;
import opentera.util.GuiUtils;

public final class LobbySearchScreen extends GuiScreen {
    private final LobbySearch search;

    public LobbySearchScreen(LobbySearch search) {
        this.search = search;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private float buttonWidth() {
        return TeraFont.sansBold(11.5f).width("stop searching") + 34;
    }

    private boolean hovered(int mouseX, int mouseY) {
        return GuiUtils.contains(mouseX / ClickGuiState.scale, mouseY / ClickGuiState.scale,
                (ClickGuiState.width - buttonWidth()) / 2, ClickGuiState.height / 2 + 26, buttonWidth(), 28);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        ClickGuiState.updateResolution();
        GlStateManager.pushMatrix();
        GlStateManager.scale(ClickGuiState.scale, ClickGuiState.scale, 1);
        float x = ClickGuiState.width / 2, y = ClickGuiState.height / 2;
        GuiUtils.shadow(x - 180, y - 78, 360, 156, 14, 26, 6, 0x80000000);
        GuiUtils.roundedRect(x - 180, y - 78, 360, 156, 14, Theme.DARK_PANEL);
        GuiUtils.stroke(x - 180, y - 78, 360, 156, 14, 1, Theme.PANEL_BORDER);
        TeraFont.sansBold(15).drawCentered("lobby search", x, y - 32, Theme.TEXT);
        TeraFont.sans(11).drawCentered(search.status(), x, y - 4, Theme.COUNT);
        float width = buttonWidth();
        boolean hover = hovered(mouseX, mouseY);
        GuiUtils.roundedRect(x - width / 2, y + 26, width, 28, 8, hover ? 0x29FFFFFF : 0x14FFFFFF);
        GuiUtils.stroke(x - width / 2, y + 26, width, 28, 8, 1, hover ? Theme.DEFAULT_ACCENT : 0x66FFFFFF);
        TeraFont.sansBold(11.5f).drawCentered("stop searching", x, y + 40, Theme.TEXT);
        GlStateManager.popMatrix();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (button == 0 && hovered(mouseX, mouseY)) search.stop();
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == 1) search.stop();
    }
}
