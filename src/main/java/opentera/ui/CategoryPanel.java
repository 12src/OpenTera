package opentera.ui;

import java.util.ArrayList;
import java.util.List;
import opentera.config.BooleanOption;
import opentera.config.KeybindOption;
import opentera.font.TeraFont;
import opentera.module.Category;
import opentera.module.Module;
import opentera.util.GuiUtils;
import opentera.util.ModuleUtils;

public class CategoryPanel extends GuiWindow {
    static final float HEADER_HEIGHT = 40;
    static final float ROW_HEIGHT = 31;
    private static final float PADDING = 6;
    private static final float ROW_GAP = 2;
    private final Category category;
    private final List<Module> modules = new ArrayList<>();

    public CategoryPanel(Category category) {
        this.category = category;
        for (Module module : ModuleUtils.modules()) {
            if (category.equals(module.getCategory()) && ModuleUtils.hasOptions(module)) {
                modules.add(module);
            }
        }
    }

    private float viewHeight() {
        float available = ClickGuiState.height - Theme.BOTTOM_MARGIN - y - HEADER_HEIGHT;
        return Math.max(ROW_HEIGHT, Math.min(contentHeight(), available));
    }

    private float contentHeight() {
        if (modules.isEmpty()) return 0;
        return 2 * PADDING + modules.size() * ROW_HEIGHT + (modules.size() - 1) * ROW_GAP;
    }

    private int enabledCount() {
        int count = 0;
        for (Module module : modules) {
            BooleanOption option = ModuleUtils.enabled(module);
            if (option != null && option.get()) count++;
        }
        return count;
    }

    private static boolean isSelected(Module module) {
        Palette palette = ClickGuiState.palette;
        return palette != null && palette.isOpen() && !palette.isSearching() && palette.selectedModule() == module;
    }

    static String keyLabel(Module module) {
        KeybindOption binding = ModuleUtils.keybind(module);
        return binding == null || binding.getKeys().isEmpty() ? "—" : binding.getText();
    }

    @Override
    protected void drawContents(double mouseX, double mouseY) {
        float view = viewHeight();
        height = HEADER_HEIGHT + view;
        GuiUtils.shadow(x, y, width, height, Theme.PANEL_RADIUS, dragging ? 74 : 54, dragging ? 32 : 22,
                GuiUtils.withAlpha(Theme.SHADOW, dragging ? 168 : 128));
        GuiUtils.roundedRect(x, y, width, height, Theme.PANEL_RADIUS, Theme.PANEL);
        drawHeader();
        drawRows(mouseX, mouseY, view);
        GuiUtils.stroke(x, y, width, height, Theme.PANEL_RADIUS, 1, dragging ? Theme.accent(122) : Theme.PANEL_BORDER);
    }

    private void drawHeader() {
        float center = y + HEADER_HEIGHT / 2;
        GuiUtils.shadow(x + 13, center - 3.5f, 7, 7, 3.5, 9, 0, category.getColor());
        GuiUtils.roundedRect(x + 13, center - 3.5f, 7, 7, 3.5, category.getColor());
        TeraFont title = TeraFont.sansBold(12.5f);
        TeraFont counter = TeraFont.mono(10);
        String count = enabledCount() + "/" + modules.size();
        float available = width - 13 - 7 - Theme.LABEL_GAP - counter.width(count) - 13 - 6;
        title.drawMiddle(title.ellipsize(category.getName(), available), x + 13 + 7 + Theme.LABEL_GAP, center, Theme.TEXT);
        counter.drawRight(count, x + width - 13, center, Theme.COUNT);
        GuiUtils.rect(x, y + HEADER_HEIGHT - 1, width, 1, Theme.DIVIDER);
    }

    private void drawRows(double mouseX, double mouseY, float view) {
        float top = y + HEADER_HEIGHT;
        updateScroll(contentHeight(), view);
        scissor(x, top, width, view);
        try {
            float row = top + PADDING - scroll;
            for (Module module : modules) {
                if (row + ROW_HEIGHT >= top && row <= top + view) {
                    drawRow(module, row, mouseX, mouseY, top, view);
                }
                row += ROW_HEIGHT + ROW_GAP;
            }
        } finally {
            GuiUtils.endScissor();
        }
        GuiUtils.scrollbar(x + width, top, view, contentHeight(), scroll, Theme.SCROLLBAR);
    }

    private void drawRow(Module module, float row, double mouseX, double mouseY, float top, float view) {
        float left = x + PADDING;
        float rowWidth = width - 2 * PADDING;
        BooleanOption option = ModuleUtils.enabled(module);
        boolean enabled = option != null && option.get();
        boolean hovered = GuiUtils.contains(mouseX, mouseY, left, row, rowWidth, ROW_HEIGHT)
                && GuiUtils.contains(mouseX, mouseY, x, top, width, view);
        if (isSelected(module)) {
            GuiUtils.roundedRect(left, row, rowWidth, ROW_HEIGHT, Theme.ROW_RADIUS, Theme.accent(31));
            GuiUtils.stroke(left, row, rowWidth, ROW_HEIGHT, Theme.ROW_RADIUS, 1, Theme.accent(82));
        } else {
            if (enabled) GuiUtils.roundedRect(left, row, rowWidth, ROW_HEIGHT, Theme.ROW_RADIUS, Theme.ROW_ENABLED);
            if (hovered) GuiUtils.roundedRect(left, row, rowWidth, ROW_HEIGHT, Theme.ROW_RADIUS, Theme.ROW_HOVER);
        }

        float center = row + ROW_HEIGHT / 2;
        float switchX = left + rowWidth - 8 - 28;
        if (option != null) {
            GuiUtils.toggle(switchX, center - 8, 28, 16, 12, 2, ClickGuiState.animate(option, enabled),
                    Theme.SWITCH_OFF, Theme.accent(), Theme.WHITE);
        }
        TeraFont key = TeraFont.mono(10);
        float right = option == null ? left + rowWidth - 8 : switchX - Theme.LABEL_GAP;
        String label = key.ellipsize(keyLabel(module), (right - left) / 2);
        key.drawRight(label, right, center, Theme.KEY_LABEL);
        TeraFont name = TeraFont.sans(12.5f);
        float available = right - key.width(label) - Theme.LABEL_GAP - (left + 8);
        name.drawMiddle(name.ellipsize(module.getName(), available), left + 8, center,
                enabled ? Theme.TEXT : Theme.MUTED_TEXT);
    }

    @Override
    protected void handleClick(double mouseX, double mouseY, int button) {
        float top = y + HEADER_HEIGHT;
        if (!GuiUtils.contains(mouseX, mouseY, x, top, width, viewHeight())) return;
        float row = top + PADDING - scroll;
        float left = x + PADDING;
        float rowWidth = width - 2 * PADDING;
        for (Module module : modules) {
            if (GuiUtils.contains(mouseX, mouseY, left, row, rowWidth, ROW_HEIGHT)) {
                BooleanOption option = ModuleUtils.enabled(module);
                float switchX = left + rowWidth - 8 - 28;
                if (option != null && GuiUtils.contains(mouseX, mouseY, switchX, row + ROW_HEIGHT / 2 - 8, 28, 16)) {
                    if (button == 0) option.set(!option.get());
                    return;
                }
                if (button == 0 || button == 1) ClickGuiState.showModule(module);
                return;
            }
            row += ROW_HEIGHT + ROW_GAP;
        }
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
