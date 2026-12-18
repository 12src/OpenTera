package opentera.ui;

import java.io.IOException;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import opentera.config.Anchor;
import opentera.config.ConfigStore;
import opentera.config.PositionOption;
import opentera.font.TeraFont;
import opentera.util.GuiUtils;
import opentera.util.ModuleUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class WidgetEditScreen extends GuiScreen {
    private static final Logger LOGGER = LogManager.getLogger(WidgetEditScreen.class);

    private Widget dragging;
    private float grabX;
    private float grabY;
    private float dragX;
    private float dragY;

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void onGuiClosed() {
        if (!ClickGuiState.module.getAutoSave().get()) return;
        ConfigStore store = ModuleUtils.store();
        try {
            store.save(ModuleUtils.config(), store.getActiveName());
        } catch (IOException failure) {
            LOGGER.error("Failed to save default config", failure);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        ClickGuiState.updateResolution();
        drawDefaultBackground();
        float scale = ClickGuiState.scale;
        double mx = mouseX / scale;
        double my = mouseY / scale;
        GlStateManager.pushMatrix();
        GlStateManager.scale(scale, scale, 1);
        for (int i = 1; i < 3; i++) {
            float x = ClickGuiState.width * i / 3;
            float y = ClickGuiState.height * i / 3;
            GuiUtils.line(x, 0, x, ClickGuiState.height, 1, Theme.DIVIDER);
            GuiUtils.line(0, y, ClickGuiState.width, y, 1, Theme.DIVIDER);
        }
        if (dragging != null) {
            dragX = (float) (mx - grabX);
            dragY = (float) (my - grabY);
        }
        for (Widget widget : WidgetUtils.visible) {
            float w = widget.scaledWidth();
            float h = widget.scaledHeight();
            float x = widget == dragging ? dragX : WidgetUtils.screenX(widget);
            float y = widget == dragging ? dragY : WidgetUtils.screenY(widget);
            widget.render(x, y);
            boolean active = widget == dragging || GuiUtils.contains(mx, my, x, y, w, h);
            GuiUtils.stroke(x - 4, y - 4, w + 8, h + 8, 8, 1, active ? Theme.accent() : 0x33ffffff);
            float labelY = y - 24;
            drawLabel(widget, x - 4, labelY < 2 ? y + h + 6 : labelY, active);
        }
        TeraFont.mono(11).drawCentered(
                "drag a widget → it keeps the corner you drop it in, or the gap to the neighbour you drop it beside",
                ClickGuiState.width / 2, ClickGuiState.height - 90, Theme.COUNT);
        GlStateManager.popMatrix();
    }

    private static void drawLabel(Widget widget, float x, float y, boolean active) {
        TeraFont font = TeraFont.mono(10);
        PositionOption pos = widget.position();
        String text = widget.name() + "  " + pos.getAnchor().getName();
        if (pos.getReference() != null) text += " → " + pos.getReference();
        float width = font.width(text) + 14;
        GuiUtils.roundedRect(x, y, width, 18, 5, active ? Theme.accent(46) : Theme.ROW_HOVER);
        GuiUtils.stroke(x, y, width, 18, 5, 1, active ? Theme.accent(128) : Theme.WHITE_1A);
        font.drawCentered(text, x + width / 2, y + 9, active ? Theme.accent() : 0x8cffffff);
    }

    @Override
    public void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (button != 0) return;
        float mx = mouseX / ClickGuiState.scale;
        float my = mouseY / ClickGuiState.scale;
        for (int i = WidgetUtils.visible.size() - 1; i >= 0; i--) {
            Widget widget = WidgetUtils.visible.get(i);
            float x = WidgetUtils.screenX(widget);
            float y = WidgetUtils.screenY(widget);
            if (!GuiUtils.contains(mx, my, x, y, widget.scaledWidth(), widget.scaledHeight())) continue;
            dragging = widget;
            grabX = mx - x;
            grabY = my - y;
            dragX = x;
            dragY = y;
            return;
        }
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY, int button) {
        if (dragging == null) return;
        Widget other = WidgetUtils.nearest(dragging, dragX, dragY);
        if (other != null) {
            WidgetUtils.attach(dragging, other, dragX, dragY);
        } else {
            int column = (int) ((dragX + dragging.scaledWidth() / 2) / (ClickGuiState.width / 3));
            int row = (int) ((dragY + dragging.scaledHeight() / 2) / (ClickGuiState.height / 3));
            WidgetUtils.place(dragging, Anchor.at(column, row), dragX, dragY);
        }
        dragging = null;
    }
}
