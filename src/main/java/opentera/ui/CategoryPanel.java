package opentera.ui;

import java.util.ArrayList;
import java.util.List;
import opentera.config.BooleanOption;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.module.Modules;
import opentera.render.GuiUtils;
import opentera.render.GuiViewport;
import opentera.render.font.TeraFont;

public class CategoryPanel extends GuiWindow {
    static final float HEADER_HEIGHT = 40;
    private static final float BOTTOM_MARGIN = 52;
    private static final float PANEL_RADIUS = 12;
    private static final float ROW_RADIUS = 8;
    private static final float LABEL_GAP = 9;
    private static final ModuleRows ROWS = ModuleRows.CATEGORY;
    private final Category category;
    private final List<Module> modules = new ArrayList<>();

    public CategoryPanel(Category category) {
        this.category = category;
        for (Module module : Modules.all()) {
            if (category.equals(module.getCategory()) && Modules.hasOptions(module)) {
                modules.add(module);
            }
        }
    }

    private float viewHeight() {
        float available = GuiViewport.height() - BOTTOM_MARGIN - y - HEADER_HEIGHT;
        return Math.max(ROWS.height, Math.min(contentHeight(), available));
    }

    private float contentHeight() {
        return ROWS.contentHeight(modules.size());
    }

    private int enabledCount() {
        int count = 0;
        for (Module module : modules) {
            BooleanOption option = ModuleToggle.enabled(module);
            if (option != null && option.get()) count++;
        }
        return count;
    }

    private static boolean isSelected(Module module) {
        Palette palette = ClickGuiState.palette;
        return palette != null && palette.isOpen() && !palette.isSearching() && palette.selectedModule() == module;
    }

    @Override
    protected void drawContents(double mouseX, double mouseY) {
        float view = viewHeight();
        height = HEADER_HEIGHT + view;
        GuiUtils.shadow(x, y, width, height, PANEL_RADIUS, dragging ? 74 : 54, dragging ? 32 : 22,
                GuiUtils.withAlpha(Theme.SHADOW, dragging ? 168 : 128));
        GuiUtils.roundedRect(x, y, width, height, PANEL_RADIUS, Theme.PANEL);
        drawHeader();
        drawRows(mouseX, mouseY, view);
        GuiUtils.stroke(x, y, width, height, PANEL_RADIUS, 1, dragging ? Theme.accent(122) : Theme.PANEL_BORDER);
    }

    private void drawHeader() {
        float center = y + HEADER_HEIGHT / 2;
        GuiUtils.shadow(x + 13, center - 3.5f, 7, 7, 3.5, 9, 0, category.getColor());
        GuiUtils.roundedRect(x + 13, center - 3.5f, 7, 7, 3.5, category.getColor());
        TeraFont title = TeraFont.sansBold(12.5f);
        TeraFont counter = TeraFont.mono(10);
        String count = enabledCount() + "/" + modules.size();
        float available = width - 13 - 7 - LABEL_GAP - counter.width(count) - 13 - 6;
        title.drawMiddle(title.ellipsize(category.getName(), available), x + 13 + 7 + LABEL_GAP, center, Theme.TEXT);
        counter.drawRight(count, x + width - 13, center, Theme.COUNT);
        GuiUtils.rect(x, y + HEADER_HEIGHT - 1, width, 1, Theme.DIVIDER);
    }

    private void drawRows(double mouseX, double mouseY, float view) {
        float top = y + HEADER_HEIGHT;
        updateScroll(contentHeight(), view);
        scissor(x, top, width, view);
        ROWS.draw(modules, top, view, scroll, (module, row) -> drawRow(module, row, mouseX, mouseY, top, view));
        GuiUtils.endScissor();
        GuiUtils.scrollbar(x + width, top, view, contentHeight(), scroll, Theme.SCROLLBAR);
    }

    private void drawRow(Module module, float row, double mouseX, double mouseY, float top, float view) {
        float left = x + ROWS.inset;
        float rowWidth = width - 2 * ROWS.inset;
        BooleanOption option = ModuleToggle.enabled(module);
        boolean enabled = option != null && option.get();
        boolean hovered = GuiUtils.contains(mouseX, mouseY, left, row, rowWidth, ROWS.height)
                && GuiUtils.contains(mouseX, mouseY, x, top, width, view);
        if (isSelected(module)) {
            GuiUtils.roundedRect(left, row, rowWidth, ROWS.height, ROW_RADIUS, Theme.accent(31));
            GuiUtils.stroke(left, row, rowWidth, ROWS.height, ROW_RADIUS, 1, Theme.accent(82));
        } else {
            if (enabled) GuiUtils.roundedRect(left, row, rowWidth, ROWS.height, ROW_RADIUS, Theme.ROW_ENABLED);
            if (hovered) GuiUtils.roundedRect(left, row, rowWidth, ROWS.height, ROW_RADIUS, Theme.ROW_HOVER);
        }

        float center = row + ROWS.height / 2;
        float switchX = ROWS.switchX(left, rowWidth);
        if (option != null) ROWS.drawSwitch(switchX, center, option, enabled);
        TeraFont key = TeraFont.mono(10);
        float right = option == null ? left + rowWidth - ROWS.switchMargin : switchX - LABEL_GAP;
        String label = key.ellipsize(ModuleRows.keyLabel(module), (right - left) / 2);
        key.drawRight(label, right, center, Theme.KEY_LABEL);
        TeraFont name = TeraFont.sans(12.5f);
        float available = right - key.width(label) - LABEL_GAP - (left + 8);
        name.drawMiddle(name.ellipsize(module.getName(), available), left + 8, center,
                enabled ? Theme.TEXT : Theme.MUTED_TEXT);
    }

    @Override
    protected void handleClick(double mouseX, double mouseY, int button) {
        float top = y + HEADER_HEIGHT;
        if (!GuiUtils.contains(mouseX, mouseY, x, top, width, viewHeight())) return;
        ROWS.click(this, modules, top, mouseX, mouseY, button);
    }

    @Override
    protected boolean isDragRegion(double mouseX, double mouseY) {
        return GuiUtils.contains(mouseX, mouseY, x, y, width, HEADER_HEIGHT);
    }

    @Override
    protected boolean isControl(double mouseX, double mouseY) {
        return false;
    }
}
