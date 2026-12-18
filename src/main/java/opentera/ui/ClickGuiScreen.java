package opentera.ui;

import java.io.IOException;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ChatAllowedCharacters;
import opentera.config.BooleanOption;
import opentera.config.ConfigStore;
import opentera.font.TeraFont;
import opentera.module.Module;
import opentera.util.GuiUtils;
import opentera.util.ModuleUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

public class ClickGuiScreen extends GuiScreen {
    private static final Logger LOGGER = LogManager.getLogger(ClickGuiScreen.class);
    private static final double OFFSCREEN = -1_000_000;
    private static final String SOURCE_VERSION = "6cfb2620";
    private static final String TITLE = "tera";
    private static final String SEARCH = "Type to search modules";
    private static final String ARRANGE = "drag panel & palette headers to arrange";
    private static final String OPTIONS = "click a module → options in the palette";
    private static final String RESET = "reset layout";
    private static final float SEARCH_TOP = 34;
    private static final float SEARCH_HEIGHT = 26;
    private static final float FOOTER_MARGIN = 26;
    private static final float RESET_HEIGHT = 18;

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        ClickGuiState.resetAnimation(ClickGuiScreen.class);
        ClickGuiState.prepare();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        ClickGuiState.keyCapture.finish();
        BooleanOption enabled = ModuleUtils.enabled(ClickGuiState.module);
        if (enabled != null && enabled.get()) enabled.set(false);
        if (!ClickGuiState.module.getAutoSave().get()) return;
        ConfigStore store = ModuleUtils.store();
        try {
            store.save(ModuleUtils.config(), store.getActiveName());
        } catch (IOException failure) {
            LOGGER.error("Failed to save default config", failure);
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        ClickGuiState.keyCapture.update();
        ClickGuiState.beginFrame();
        ClickGuiState.prepare();
        float progress = ClickGuiState.animate(ClickGuiScreen.class, true);
        float fade = 1 - (1 - progress) * (1 - progress);
        drawGradientRect(0, 0, width, height, GuiUtils.withAlpha(0xc0101010, (int) (192 * fade)),
                GuiUtils.withAlpha(0xd0101010, (int) (208 * fade)));

        float scale = ClickGuiState.scale;
        double x = mouseX / scale;
        double y = mouseY / scale;
        GlStateManager.pushMatrix();
        try {
            GlStateManager.scale(scale, scale, 1);
            List<GuiWindow> windows = ClickGuiState.windows(false);
            for (GuiWindow window : windows) window.updateDrag(x, y);
            int hovered = ClickGuiState.colorPicker != null ? windows.size() : topWindowAt(windows, x, y);
            drawChrome(hovered < 0 ? x : OFFSCREEN, hovered < 0 ? y : OFFSCREEN);
            for (int i = 0; i < windows.size(); i++) {
                GuiWindow window = windows.get(i);
                if (window == ClickGuiState.palette) blurPalette(ClickGuiState.palette);
                window.draw(i < hovered ? OFFSCREEN : x, i < hovered ? OFFSCREEN : y);
            }
            if (ClickGuiState.colorPicker != null) ClickGuiState.colorPicker.draw(x, y);
            drawTooltip();
        } finally {
            GlStateManager.popMatrix();
        }
    }

    private static void blurPalette(Palette palette) {
        float scale = palette.getScale();
        GuiUtils.blur(palette.x, palette.y, palette.width * scale, palette.updateHeight() * scale,
                14 * scale, 5, ClickGuiState.scale);
    }

    private static int topWindowAt(List<GuiWindow> windows, double x, double y) {
        for (int i = windows.size() - 1; i >= 0; i--) {
            if (windows.get(i).contains(x, y)) return i;
        }
        return -1;
    }

    public static String versionLabel() {
        return SOURCE_VERSION + " · 1.8.9";
    }

    private static float versionLeft() {
        return Theme.PANEL_MARGIN + TeraFont.sansBold(15).width(TITLE) + 14;
    }

    private static float searchLeft() {
        return versionLeft() + TeraFont.mono(10).width(versionLabel()) + 14 + 8;
    }

    private static float searchWidth() {
        return 27 + TeraFont.sans(11.5f).width(SEARCH) + 10;
    }

    private static float footerCenter() {
        return ClickGuiState.height - FOOTER_MARGIN - RESET_HEIGHT / 2;
    }

    private static float resetLeft(TeraFont font) {
        return Theme.PANEL_MARGIN + font.width(ARRANGE) + 16 + font.width(OPTIONS) + 16;
    }

    private static float resetWidth(TeraFont font) {
        return font.width(RESET) + 16;
    }

    private static void drawChrome(double mouseX, double mouseY) {
        float center = SEARCH_TOP + SEARCH_HEIGHT / 2;
        TeraFont.sansBold(15).drawMiddle(TITLE, Theme.PANEL_MARGIN, center, Theme.LIGHT_GRAY);
        TeraFont.mono(10).drawMiddle(versionLabel(), versionLeft(), center, Theme.COUNT);
        drawSearch(mouseX, mouseY, center);
        drawFooter(mouseX, mouseY);
    }

    private static void drawSearch(double mouseX, double mouseY, float center) {
        boolean active = ClickGuiState.palette.isOpen() && ClickGuiState.palette.isSearching();
        float left = searchLeft();
        float width = searchWidth();
        boolean hover = !active && GuiUtils.contains(mouseX, mouseY, left, SEARCH_TOP, width, SEARCH_HEIGHT);
        int fill = active ? Theme.accent(31) : hover ? Theme.WHITE_1A : 0x0dffffff;
        GuiUtils.roundedRect(left, SEARCH_TOP, width, SEARCH_HEIGHT, 8, fill);
        GuiUtils.stroke(left, SEARCH_TOP, width, SEARCH_HEIGHT, 8, 1, active ? Theme.accent(102) : Theme.WHITE_1A);
        int color = active ? Theme.accent() : 0x66ffffff;
        drawSearchIcon(left + 8 + 6, center, 12, color);
        TeraFont.sans(11.5f).drawMiddle(SEARCH, left + 8 + 19, center, color);
    }

    private static void drawSearchIcon(float centerX, float centerY, float size, int color) {
        float radius = size * 0.3f;
        float left = centerX - size / 2;
        float top = centerY - size / 2;
        float weight = size * 0.1f;
        GuiUtils.stroke(left, top, radius * 2, radius * 2, radius, weight, color);
        GuiUtils.line(left + radius * 1.55f, top + radius * 1.55f,
                centerX + size / 2, centerY + size / 2, weight, color);
    }

    private static void drawFooter(double mouseX, double mouseY) {
        TeraFont font = TeraFont.mono(11);
        float center = footerCenter();
        font.drawMiddle(ARRANGE, Theme.PANEL_MARGIN, center, Theme.COUNT);
        font.drawMiddle(OPTIONS, Theme.PANEL_MARGIN + (font.width(ARRANGE) + 16), center, Theme.COUNT);
        float left = resetLeft(font);
        float top = center - RESET_HEIGHT / 2;
        float width = resetWidth(font);
        boolean hover = GuiUtils.contains(mouseX, mouseY, left, top, width, RESET_HEIGHT);
        GuiUtils.roundedRect(left, top, width, RESET_HEIGHT, 5, hover ? Theme.WHITE_1A : Theme.ROW_HOVER);
        GuiUtils.stroke(left, top, width, RESET_HEIGHT, 5, 1, Theme.WHITE_1A);
        font.drawCentered(RESET, left + width / 2, center, 0x8cffffff);

        int count = 0;
        for (Module module : ModuleUtils.modules()) {
            BooleanOption enabled = ModuleUtils.enabled(module);
            if (enabled != null && enabled.get()) count++;
        }
        String status = count + " enabled · " + ModuleUtils.modules().size() + " modules";
        font.drawRight(status, ClickGuiState.width - Theme.PANEL_MARGIN, center, Theme.accent());
    }

    private static void drawTooltip() {
        Tooltip tip = ClickGuiState.getTooltip();
        if (tip == null) return;
        TeraFont font = TeraFont.sans(11);
        float width = Theme.TOOLTIP_WIDTH;
        List<String> lines = font.wrap(tip.text, width - 22);
        float lineHeight = 16.5f;
        float height = 18 + lines.size() * lineHeight;
        float x = GuiUtils.clamp(tip.x, 8, Math.max(8, ClickGuiState.width - width - 8));
        float y = GuiUtils.clamp(tip.up ? tip.y - height : tip.y, 8, Math.max(8, ClickGuiState.height - height - 8));
        GuiUtils.shadow(x, y, width, height, 9, 38, 16, GuiUtils.withAlpha(Theme.SHADOW, 168));
        GuiUtils.roundedRect(x, y, width, height, 9, Theme.DARK_SURFACE);
        GuiUtils.stroke(x, y, width, height, 9, 1, Theme.WHITE_24);
        float top = y + 9;
        for (String line : lines) {
            font.drawMiddle(line, x + 11, top + lineHeight / 2, Theme.WHITE_B8);
            top += lineHeight;
        }
    }

    @Override
    public void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (ClickGuiState.keyCapture.mouseClicked(button)) return;
        double x = mouseX / ClickGuiState.scale;
        double y = mouseY / ClickGuiState.scale;
        ClickGuiState.keyCapture.finish();
        if (ClickGuiState.colorPicker != null) {
            if (!ClickGuiState.colorPicker.mouseClicked(x, y, button)) {
                ClickGuiState.colorPicker.commit();
                ClickGuiState.colorPicker = null;
            }
            return;
        }
        for (GuiWindow window : ClickGuiState.windows(true)) {
            if (window.mouseClicked(x, y, button)) return;
        }
        if (button == 0) clickChrome(x, y);
    }

    private static void clickChrome(double x, double y) {
        if (GuiUtils.contains(x, y, searchLeft(), SEARCH_TOP, searchWidth(), SEARCH_HEIGHT)) {
            ClickGuiState.palette.openSearch();
            return;
        }
        TeraFont font = TeraFont.mono(11);
        if (GuiUtils.contains(x, y, resetLeft(font), footerCenter() - RESET_HEIGHT / 2, resetWidth(font), RESET_HEIGHT)) {
            ClickGuiState.resetLayout();
        }
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY, int button) {
        for (GuiWindow window : ClickGuiState.windows(false)) window.release();
        OptionRow.releaseSlider();
        if (ClickGuiState.colorPicker != null) ClickGuiState.colorPicker.release();
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int delta = Mouse.getEventDWheel();
        if (delta == 0) return;
        double x = Mouse.getEventX() * width / (double) mc.displayWidth / ClickGuiState.scale;
        double y = (height - Mouse.getEventY() * height / (double) mc.displayHeight - 1) / ClickGuiState.scale;
        for (GuiWindow window : ClickGuiState.windows(true)) {
            if (window.contains(x, y)) {
                window.scroll(Integer.signum(delta));
                return;
            }
        }
    }

    @Override
    public void keyTyped(char typedChar, int keyCode) throws IOException {
        if (ClickGuiState.keyCapture.keyTyped(keyCode)) return;
        if (keyCode == Keyboard.KEY_ESCAPE) {
            dismiss();
            return;
        }
        if (ClickGuiState.colorPicker != null && ClickGuiState.colorPicker.keyTyped(typedChar, keyCode)) return;
        if (ClickGuiState.palette.keyTyped(typedChar, keyCode)) return;
        if (ClickGuiState.colorPicker == null && ChatAllowedCharacters.isAllowedCharacter(typedChar)) {
            ClickGuiState.palette.openSearch();
            ClickGuiState.palette.keyTyped(typedChar, keyCode);
        }
    }

    private void dismiss() {
        if (ClickGuiState.colorPicker != null) {
            ClickGuiState.colorPicker = null;
        } else if (ClickGuiState.pinnedRow != null) {
            ClickGuiState.clearTooltip();
        } else if (ClickGuiState.palette.isOpen()) {
            ClickGuiState.palette.close();
        } else {
            mc.displayGuiScreen(null);
        }
    }
}
