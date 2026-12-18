package opentera.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.config.OptionType;
import opentera.font.TeraFont;
import opentera.module.Module;
import opentera.util.GuiUtils;
import opentera.util.ModuleUtils;

public class Palette extends GuiWindow {
    private static final float SEARCH_HEADER = 48;
    private static final float OPTIONS_HEADER = 44;
    private static final float RESULT_HEIGHT = 34;
    private static final float RESULT_GAP = 2;
    private static final float RESULT_INSET = 7;
    private static final float OPTIONS_INSET = 16;
    private static final float OPTIONS_PADDING = 14;
    private static final float LINE_HEIGHT = 17.25f;
    private static final String BACK = "← back to search";
    private static final String CLOSE = "ESC close";

    private boolean open;
    private boolean searching = true;
    private Module selected;
    private final List<PaletteGroup<OptionRow>> groups = new ArrayList<>();
    private final TeraTextField search = new TeraTextField(TeraFont.sans(Theme.SEARCH_FONT_SIZE), 48);
    private float scale = 1;

    public Palette() {
        search.setPlaceholder("Search modules…");
    }

    public boolean isOpen() {
        return open;
    }

    public boolean isSearching() {
        return searching;
    }

    public Module selectedModule() {
        return selected;
    }

    public void close() {
        open = false;
        release();
        search.setFocused(false);
        blurRows();
        ClickGuiState.clearTooltip();
        ClickGuiState.keyCapture.cancel();
    }

    public void openSearch() {
        open = true;
        searching = true;
        resetScroll();
        blurRows();
        ClickGuiState.clearTooltip();
        search.setFocused(true);
        search.setCursorPositionEnd();
        search.setSelectionPos(0);
        bringToFront();
    }

    public void openModule(Module module) {
        selected = module;
        open = true;
        searching = false;
        resetScroll();
        search.setFocused(false);
        rebuildRows();
    }

    private void rebuildRows() {
        groups.clear();
        if (selected == null) return;
        ModuleConfig settings = ModuleUtils.config().getModule(selected.getName());
        if (settings == null) return;
        for (ModuleConfigGroup group : settings.getGroups()) {
            if (group.getName() == null) continue;
            List<OptionRow> rows = new ArrayList<>();
            for (Map.Entry<String, OptionType> entry : group.getTypes().entrySet()) {
                OptionRow row = OptionRow.of(group, entry.getKey(), entry.getValue());
                if (row != null) rows.add(row);
            }
            if (!rows.isEmpty()) groups.add(new PaletteGroup<>(group.getName(), rows));
        }
    }

    private void blurRows() {
        for (PaletteGroup<OptionRow> group : groups) {
            for (OptionRow row : group.rows()) row.blur();
        }
    }

    private List<Module> matches() {
        String query = search.getText().trim().toLowerCase();
        List<Module> found = new ArrayList<>();
        for (Module module : ModuleUtils.modules()) {
            if (!ModuleUtils.hasOptions(module)) continue;
            if (query.isEmpty() || module.getName().toLowerCase().contains(query)
                    || module.getCategory().getName().toLowerCase().contains(query)) {
                found.add(module);
            }
        }
        return found;
    }

    private float headerHeight() {
        return searching ? SEARCH_HEADER : OPTIONS_HEADER;
    }

    private float footerHeight() {
        return searching ? 33 : 41;
    }

    private float resultsHeight(int count) {
        if (count == 0) return 54;
        return 2 * RESULT_INSET + count * RESULT_HEIGHT + (count - 1) * RESULT_GAP;
    }

    private boolean hasDescription() {
        return selected != null && !selected.getDescription().isEmpty();
    }

    private List<String> description() {
        if (!hasDescription()) return Collections.emptyList();
        return TeraFont.sans(11.5f).wrap(selected.getDescription(), width - 2 * OPTIONS_INSET);
    }

    private float descriptionHeight(List<String> lines) {
        return hasDescription() ? lines.size() * LINE_HEIGHT + Theme.PALETTE_PADDING : 0;
    }

    private float optionsHeight(List<String> lines) {
        float total = descriptionHeight(lines);
        for (int i = 0; i < groups.size(); i++) {
            PaletteGroup<OptionRow> group = groups.get(i);
            total += Theme.GROUP_HEADER_HEIGHT;
            if (!ClickGuiState.isCollapsed(selected, group.name())) {
                for (OptionRow row : group.rows()) total += Theme.OPTION_GAP + row.height();
            }
            if (i + 1 < groups.size()) total += Theme.PALETTE_PADDING;
        }
        return total + 2 * OPTIONS_PADDING;
    }

    private float viewHeight(float content) {
        return Math.min(searching ? Theme.MAX_SEARCH_HEIGHT : Theme.MAX_OPTIONS_HEIGHT, content);
    }

    float updateHeight() {
        float content = searching ? resultsHeight(matches().size()) : optionsHeight(description());
        height = headerHeight() + viewHeight(content) + footerHeight();
        return height;
    }

    @Override
    protected float getScale() {
        // A drag on Scale must keep the track in the same coordinate system until release.
        if (!OptionRow.isDraggingSlider()) scale = ClickGuiState.paletteScale();
        return scale;
    }

    @Override
    protected void drawContents(double mouseX, double mouseY) {
        List<Module> results = searching ? matches() : Collections.emptyList();
        List<String> lines = searching ? Collections.emptyList() : description();
        float content = searching ? resultsHeight(results.size()) : optionsHeight(lines);
        float view = viewHeight(content);
        height = headerHeight() + view + footerHeight();
        GuiUtils.shadow(x, y, width, height, 14, dragging ? 116 : 100, dragging ? 54 : 44,
                GuiUtils.withAlpha(Theme.SHADOW, dragging ? 199 : 184));
        GuiUtils.roundedRect(x, y, width, height, 14, Theme.DARK_PANEL);
        if (searching) drawSearchHeader(mouseX, mouseY);
        else drawModuleHeader();

        float top = y + headerHeight();
        updateScroll(content, view);
        scissor(x, top, width, view);
        try {
            if (searching) drawResults(results, top, view, mouseX, mouseY);
            else drawOptions(lines, top, view, mouseX, mouseY);
        } finally {
            GuiUtils.endScissor();
        }
        GuiUtils.scrollbar(x + width, top, view, content, scroll, Theme.SCROLLBAR);
        drawFooter(mouseX, mouseY, results.size());
        GuiUtils.stroke(x, y, width, height, 14, 1, dragging ? Theme.accent(128) : Theme.WHITE_1F);
    }

    private void drawSearchIcon(float centerX, float centerY, float size) {
        float radius = size * 0.3f;
        float left = centerX - size / 2;
        float top = centerY - size / 2;
        float weight = size * 0.09f;
        GuiUtils.stroke(left, top, radius * 2, radius * 2, radius, weight, Theme.accent());
        GuiUtils.line(left + radius * 1.55f, top + radius * 1.55f,
                centerX + size / 2, centerY + size / 2, weight, Theme.accent());
    }

    private float escapeWidth() {
        return TeraFont.mono(9).width("ESC") + 12;
    }

    private float escapeX() {
        return x + width - Theme.PALETTE_PADDING - escapeWidth();
    }

    private boolean overEscape(double mouseX, double mouseY) {
        return GuiUtils.contains(mouseX, mouseY, escapeX(), y + SEARCH_HEADER / 2 - 9, escapeWidth(), 18);
    }

    private void drawSearchHeader(double mouseX, double mouseY) {
        float center = y + SEARCH_HEADER / 2;
        drawSearchIcon(x + Theme.PALETTE_PADDING + 7.5f, center, 15);
        float left = escapeX();
        float size = escapeWidth();
        GuiUtils.roundedRect(left, center - 9, size, 18, 5,
                overEscape(mouseX, mouseY) ? Theme.WHITE_1A : Theme.ROW_HOVER);
        GuiUtils.stroke(left, center - 9, size, 18, 5, 1, Theme.WHITE_1A);
        TeraFont.mono(9).drawCentered("ESC", left + size / 2, center, 0x73ffffff);
        search.setBounds(x + Theme.PALETTE_PADDING + 15 + 11, center - 10, left - 10 - (x + 41), 20);
        search.drawTextBox();
        GuiUtils.rect(x, y + SEARCH_HEADER - 1, width, 1, Theme.PANEL_BORDER);
    }

    private void drawResults(List<Module> results, float top, float view, double mouseX, double mouseY) {
        if (results.isEmpty()) {
            TeraFont.sans(13).drawCentered("no modules match \"" + search.getText().trim() + "\"",
                    x + width / 2, top + view / 2, Theme.COUNT);
            return;
        }
        float row = top + RESULT_INSET - scroll;
        for (Module module : results) {
            if (row + RESULT_HEIGHT >= top && row <= top + view) {
                drawResult(module, row, top, view, mouseX, mouseY);
            }
            row += RESULT_HEIGHT + RESULT_GAP;
        }
    }

    private void drawResult(Module module, float row, float top, float view, double mouseX, double mouseY) {
        float left = x + RESULT_INSET;
        float rowWidth = width - 2 * RESULT_INSET;
        BooleanOption option = ModuleUtils.enabled(module);
        boolean enabled = option != null && option.get();
        boolean hovered = GuiUtils.contains(mouseX, mouseY, left, row, rowWidth, RESULT_HEIGHT)
                && GuiUtils.contains(mouseX, mouseY, x, top, width, view);
        if (selected == module) {
            GuiUtils.roundedRect(left, row, rowWidth, RESULT_HEIGHT, 9, Theme.accent(20));
            GuiUtils.stroke(left, row, rowWidth, RESULT_HEIGHT, 9, 1, Theme.accent(56));
        } else if (hovered) {
            GuiUtils.roundedRect(left, row, rowWidth, RESULT_HEIGHT, 9, Theme.ROW_HOVER);
        }
        float center = row + RESULT_HEIGHT / 2;
        int color = module.getCategory().getColor();
        if (enabled) GuiUtils.shadow(left + 10, center - 3, 6, 6, 3, 9, 0, color);
        GuiUtils.roundedRect(left + 10, center - 3, 6, 6, 3, color);
        float right = left + rowWidth - 10;
        if (option != null) {
            drawSwitch(right - 32, center, option);
            right -= 42;
        }
        TeraFont key = TeraFont.mono(10);
        String binding = CategoryPanel.keyLabel(module);
        float badgeWidth = key.width(binding) + 12;
        GuiUtils.roundedRect(right - badgeWidth, center - 8, badgeWidth, 16, 5, Theme.ROW_HOVER);
        GuiUtils.stroke(right - badgeWidth, center - 8, badgeWidth, 16, 5, 1, Theme.WHITE_1A);
        key.drawCentered(binding, right - badgeWidth / 2, center, 0x66ffffff);
        right -= badgeWidth + 10;
        TeraFont tag = TeraFont.mono(9);
        String category = module.getCategory().getName().toUpperCase();
        tag.drawRight(category, right, center, GuiUtils.withAlpha(color, 217));
        right -= tag.width(category) + 10;
        TeraFont name = TeraFont.sans(13);
        float start = left + 10 + 6 + 10;
        name.drawMiddle(name.ellipsize(module.getName(), right - start), start, center,
                enabled ? Theme.TEXT : Theme.MUTED_TEXT);
    }

    private void drawSwitch(float left, float center, BooleanOption option) {
        GuiUtils.toggle(left, center - 9, 32, 18, 14, 2, ClickGuiState.animate(option, option.get()),
                Theme.SWITCH_OFF, Theme.accent(), Theme.WHITE);
    }

    private float switchX() {
        return x + width - Theme.PALETTE_PADDING - 32;
    }

    private void drawModuleHeader() {
        if (selected == null) return;
        float center = y + OPTIONS_HEADER / 2;
        int color = selected.getCategory().getColor();
        GuiUtils.shadow(x + Theme.PALETTE_PADDING, center - 3.5f, 7, 7, 3.5, 9, 0, color);
        GuiUtils.roundedRect(x + Theme.PALETTE_PADDING, center - 3.5f, 7, 7, 3.5, color);
        BooleanOption option = ModuleUtils.enabled(selected);
        float right = x + width - Theme.PALETTE_PADDING;
        if (option != null) {
            drawSwitch(switchX(), center, option);
            right = switchX() - 9;
            TeraFont status = TeraFont.mono(10);
            String label = option.get() ? "ENABLED" : "DISABLED";
            status.drawRight(label, right, center, option.get() ? Theme.accent() : Theme.COUNT);
            right -= status.width(label);
        }
        float left = x + Theme.PALETTE_PADDING + 7 + 10;
        TeraFont title = TeraFont.sansBold(14.5f);
        left = title.drawMiddle(title.ellipsize(selected.getName(), right - left - 90), left, center, Theme.TEXT) + 10;
        TeraFont tag = TeraFont.mono(9);
        left = tag.drawMiddle(selected.getCategory().getName().toUpperCase(), left, center,
                GuiUtils.withAlpha(color, 255)) + 8;
        tag.drawMiddle("options", left, center, Theme.KEY_LABEL);
        GuiUtils.rect(x, y + OPTIONS_HEADER - 1, width, 1, Theme.PANEL_BORDER);
    }

    private int expandedRowCount() {
        int count = 0;
        for (PaletteGroup<OptionRow> group : groups) {
            if (!ClickGuiState.isCollapsed(selected, group.name())) count += group.rows().size();
        }
        return count;
    }

    private void drawOptions(List<String> lines, float top, float view, double mouseX, double mouseY) {
        float row = top + OPTIONS_PADDING - scroll;
        if (hasDescription()) {
            TeraFont font = TeraFont.sans(11.5f);
            for (String line : lines) {
                font.drawMiddle(line, x + OPTIONS_INSET, row + LINE_HEIGHT / 2, 0x6bffffff);
                row += LINE_HEIGHT;
            }
            row += Theme.PALETTE_PADDING;
        }
        int midpoint = expandedRowCount() / 2;
        int index = 0;
        for (PaletteGroup<OptionRow> group : groups) {
            boolean collapsed = ClickGuiState.isCollapsed(selected, group.name());
            boolean hovered = overGroup(mouseX, mouseY, row) && GuiUtils.contains(mouseX, mouseY, x, top, width, view);
            drawGroup(group, row, collapsed, hovered);
            row += Theme.GROUP_HEADER_HEIGHT;
            if (!collapsed) {
                for (OptionRow option : group.rows()) {
                    row += Theme.OPTION_GAP;
                    index++;
                    if (row + option.height() >= top && row <= top + view) {
                        option.draw(x + OPTIONS_INSET, row, width - 2 * OPTIONS_INSET, mouseX, mouseY, index > midpoint);
                    }
                    row += option.height();
                }
            }
            row += Theme.PALETTE_PADDING;
        }
    }

    private boolean overGroup(double mouseX, double mouseY, float row) {
        return GuiUtils.contains(mouseX, mouseY, x + OPTIONS_INSET - 6, row,
                width - 2 * OPTIONS_INSET + 12, Theme.GROUP_HEADER_HEIGHT);
    }

    private void drawGroup(PaletteGroup<OptionRow> group, float row, boolean collapsed, boolean hovered) {
        float left = x + OPTIONS_INSET;
        if (hovered) {
            GuiUtils.roundedRect(left - 6, row, width - 2 * OPTIONS_INSET + 12, Theme.GROUP_HEADER_HEIGHT,
                    6, Theme.ROW_HOVER);
        }
        float center = row + Theme.GROUP_HEADER_HEIGHT / 2;
        drawArrow(left + 4, center, ClickGuiState.animate(group, !collapsed),
                collapsed ? 0x52ffffff : Theme.accent());
        left += 17;
        TeraFont title = TeraFont.monoBold(9);
        String name = group.name().toUpperCase();
        title.drawMiddle(name, left, center, collapsed ? 0x52ffffff : 0x80ffffff);
        left += title.width(name) + 9;
        TeraFont counter = TeraFont.mono(9);
        String count = group.rows().size() + (collapsed ? " hidden" : "");
        float right = x + width - OPTIONS_INSET;
        float lineEnd = right - counter.width(count) - 9;
        GuiUtils.rect(left, center - 0.5f, Math.max(0, lineEnd - left), 1, collapsed ? 0x0dffffff : Theme.DIVIDER);
        counter.drawRight(count, right, center, 0x42ffffff);
    }

    private void drawArrow(float centerX, float centerY, float progress, int color) {
        float angle = (float) Math.toRadians(progress * 90);
        float cos = (float) Math.cos(angle);
        float sin = (float) Math.sin(angle);
        GuiUtils.triangle(centerX + (-0.5f * cos + sin) * 4, centerY + (-0.5f * sin - cos) * 4,
                centerX + cos * 4, centerY + sin * 4,
                centerX + (-0.5f * cos - sin) * 4, centerY + (-0.5f * sin + cos) * 4, color);
    }

    private float backWidth() {
        return TeraFont.mono(10).width(BACK) + 12;
    }

    private float closeWidth() {
        return TeraFont.mono(10).width(CLOSE) + 14;
    }

    private float closeX() {
        return x + width - Theme.PALETTE_PADDING - closeWidth();
    }

    private boolean overBack(double mouseX, double mouseY, float center) {
        return GuiUtils.contains(mouseX, mouseY, x + 9, center - 9, backWidth(), 18);
    }

    private boolean overClose(double mouseX, double mouseY, float center) {
        return GuiUtils.contains(mouseX, mouseY, closeX(), center - 9, closeWidth(), 18);
    }

    private void drawFooter(double mouseX, double mouseY, int count) {
        float top = y + height - footerHeight();
        GuiUtils.rect(x, top, width, 1, Theme.PANEL_BORDER);
        float center = top + footerHeight() / 2;
        TeraFont font = TeraFont.mono(10);
        if (searching) {
            font.drawMiddle("click a module for its options · drag to move", x + Theme.PALETTE_PADDING, center, Theme.COUNT);
            font.drawRight(count + " matches", x + width - Theme.PALETTE_PADDING, center, Theme.accent());
            return;
        }
        if (overBack(mouseX, mouseY, center)) {
            GuiUtils.roundedRect(x + 9, center - 9, backWidth(), 18, 5, Theme.WHITE_1A);
        }
        font.drawMiddle(BACK, x + Theme.PALETTE_PADDING, center, Theme.COUNT);
        float left = closeX();
        float size = closeWidth();
        GuiUtils.roundedRect(left, center - 9, size, 18, 5,
                overClose(mouseX, mouseY, center) ? Theme.WHITE_1A : Theme.ROW_HOVER);
        GuiUtils.stroke(left, center - 9, size, 18, 5, 1, Theme.WHITE_1A);
        font.drawCentered(CLOSE, left + size / 2, center, 0x80ffffff);
    }

    @Override
    protected boolean isDragRegion(double mouseX, double mouseY) {
        return GuiUtils.contains(mouseX, mouseY, x, y, width, headerHeight())
                || GuiUtils.contains(mouseX, mouseY, x, y + height - footerHeight(), width, footerHeight());
    }

    private boolean overSwitch(double mouseX, double mouseY) {
        return selected != null && ModuleUtils.enabled(selected) != null
                && GuiUtils.contains(mouseX, mouseY, switchX(), y + OPTIONS_HEADER / 2 - 9, 32, 18);
    }

    @Override
    protected boolean isControl(double mouseX, double mouseY) {
        if (searching) return overEscape(mouseX, mouseY) || search.contains(mouseX, mouseY);
        float center = y + height - footerHeight() / 2;
        return overSwitch(mouseX, mouseY) || overBack(mouseX, mouseY, center) || overClose(mouseX, mouseY, center);
    }

    @Override
    protected void handleClick(double mouseX, double mouseY, int button) {
        float top = y + headerHeight();
        if (GuiUtils.contains(mouseX, mouseY, x, y, width, headerHeight())) {
            if (searching) {
                if (overEscape(mouseX, mouseY)) close();
                else search.click(mouseX, mouseY, button);
            } else if (button == 0 && overSwitch(mouseX, mouseY)) {
                BooleanOption option = ModuleUtils.enabled(selected);
                option.set(!option.get());
            }
            return;
        }
        if (searching) {
            List<Module> results = matches();
            if (GuiUtils.contains(mouseX, mouseY, x, top, width, viewHeight(resultsHeight(results.size())))) {
                clickResult(results, top, mouseX, mouseY, button);
            }
            return;
        }
        float footer = y + height - footerHeight();
        if (GuiUtils.contains(mouseX, mouseY, x, footer, width, footerHeight())) {
            float center = footer + footerHeight() / 2;
            if (button == 0 && overBack(mouseX, mouseY, center)) openSearch();
            else if (button == 0 && overClose(mouseX, mouseY, center)) close();
            return;
        }
        clickOptions(top, mouseX, mouseY, button);
    }

    private void clickResult(List<Module> results, float top, double mouseX, double mouseY, int button) {
        float row = top + RESULT_INSET - scroll;
        float left = x + RESULT_INSET;
        float rowWidth = width - 2 * RESULT_INSET;
        for (Module module : results) {
            if (GuiUtils.contains(mouseX, mouseY, left, row, rowWidth, RESULT_HEIGHT)) {
                BooleanOption option = ModuleUtils.enabled(module);
                if (option != null && GuiUtils.contains(mouseX, mouseY, left + rowWidth - 10 - 32,
                        row + RESULT_HEIGHT / 2 - 9, 32, 18)) {
                    if (button == 0) option.set(!option.get());
                    return;
                }
                if (button == 0 || button == 1) ClickGuiState.showModule(module);
                return;
            }
            row += RESULT_HEIGHT + RESULT_GAP;
        }
    }

    private void clickOptions(float top, double mouseX, double mouseY, int button) {
        List<String> lines = description();
        if (!GuiUtils.contains(mouseX, mouseY, x, top, width, viewHeight(optionsHeight(lines)))) {
            blurRows();
            return;
        }
        float row = top + OPTIONS_PADDING - scroll;
        row += descriptionHeight(lines);
        for (PaletteGroup<OptionRow> group : groups) {
            if (button == 0 && overGroup(mouseX, mouseY, row)) {
                ClickGuiState.toggleGroup(selected, group.name());
                return;
            }
            row += Theme.GROUP_HEADER_HEIGHT;
            if (!ClickGuiState.isCollapsed(selected, group.name())) {
                for (OptionRow option : group.rows()) {
                    row += Theme.OPTION_GAP;
                    option.mouseClicked(x + OPTIONS_INSET, row, width - 2 * OPTIONS_INSET, mouseX, mouseY, button);
                    row += option.height();
                }
            }
            row += Theme.PALETTE_PADDING;
        }
    }

    public boolean keyTyped(char typed, int keyCode) {
        if (!open) return false;
        if (searching) {
            if (!search.isFocused()) return false;
            search.textboxKeyTyped(typed, keyCode);
            resetScroll();
            return true;
        }
        for (PaletteGroup<OptionRow> group : groups) {
            if (ClickGuiState.isCollapsed(selected, group.name())) continue;
            for (OptionRow row : group.rows()) {
                if (row.keyTyped(typed, keyCode)) return true;
            }
        }
        return false;
    }
}
