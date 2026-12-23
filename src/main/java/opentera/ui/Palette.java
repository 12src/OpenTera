package opentera.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import opentera.config.BooleanOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.config.Option;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.module.Modules;
import opentera.render.GuiUtils;
import opentera.render.font.TeraFont;

public class Palette extends GuiWindow {
    private static final float PADDING = 15;
    private static final float SEARCH_HEADER = 48;
    private static final float MAX_SEARCH_HEIGHT = 300;
    private static final ModuleRows RESULTS = ModuleRows.SEARCH;
    private static final float OPTIONS_HEADER = 44;
    private static final float MAX_OPTIONS_HEIGHT = 360;
    private static final float GROUP_HEADER_HEIGHT = 16;
    private static final float OPTION_GAP = 12;
    private static final float OPTIONS_INSET = 16;
    private static final float OPTIONS_PADDING = 14;
    private static final float LINE_HEIGHT = 17.25f;
    private static final String BACK = "← back to search";
    private static final String CLOSE = "ESC close";

    private boolean open;
    private boolean searching = true;
    private Module selected;
    private final List<PaletteGroup> groups = new ArrayList<>();
    private final TeraTextField search = new TeraTextField(TeraFont.sans(14), 48);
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
        ModuleConfig settings = Modules.settings(selected);
        if (settings == null) return;
        for (ModuleConfigGroup group : settings.getGroups()) {
            if (group.getName() == null) continue;
            List<OptionRow> rows = new ArrayList<>();
            for (Option option : group.getOptions()) {
                OptionRow row = OptionRow.of(this, option);
                if (row != null) rows.add(row);
            }
            if (!rows.isEmpty()) groups.add(new PaletteGroup(group.getName(), rows));
        }
    }

    private void blurRows() {
        for (PaletteGroup group : groups) {
            for (OptionRow row : group.rows) row.blur();
        }
    }

    private List<Module> matches() {
        String query = search.getText().trim().toLowerCase();
        List<Module> found = new ArrayList<>();
        for (Module module : Modules.all()) {
            if (!Modules.hasOptions(module)) continue;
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
        return count == 0 ? 54 : RESULTS.contentHeight(count);
    }

    private final class Layout {
        final float top = y + headerHeight();
        final List<Module> results = searching ? matches() : Collections.emptyList();
        final boolean hasDescription = !searching && selected != null && !selected.getDescription().isEmpty();
        final List<String> description = hasDescription
                ? TeraFont.sans(11.5f).wrap(selected.getDescription(), width - 2 * OPTIONS_INSET)
                : Collections.emptyList();
        final float descriptionHeight = hasDescription ? description.size() * LINE_HEIGHT + PADDING : 0;
        final float content;
        final float view;
        final int midpoint;

        Layout() {
            if (searching) {
                content = resultsHeight(results.size());
                view = Math.min(MAX_SEARCH_HEIGHT, content);
                midpoint = 0;
                return;
            }
            float total = descriptionHeight;
            int count = 0;
            for (PaletteGroup group : groups) {
                if (group != groups.get(0)) total += PADDING;
                total += GROUP_HEADER_HEIGHT;
                if (ClickGuiState.isCollapsed(selected, group.name)) continue;
                count += group.rows.size();
                for (OptionRow row : group.rows) total += OPTION_GAP + row.height();
            }
            content = total + 2 * OPTIONS_PADDING;
            view = Math.min(MAX_OPTIONS_HEIGHT, content);
            midpoint = count / 2;
        }

        void visitOptions(HeaderAction header, RowAction action) {
            float row = top + OPTIONS_PADDING - scroll + descriptionHeight;
            int index = 0;
            for (PaletteGroup group : groups) {
                boolean collapsed = ClickGuiState.isCollapsed(selected, group.name);
                if (header.visit(group, row, collapsed)) return;
                row += GROUP_HEADER_HEIGHT;
                if (!collapsed) {
                    for (OptionRow option : group.rows) {
                        row += OPTION_GAP;
                        action.visit(option, row, ++index > midpoint);
                        row += option.height();
                    }
                }
                row += PADDING;
            }
        }
    }

    private interface HeaderAction {
        boolean visit(PaletteGroup group, float y, boolean collapsed);
    }

    private interface RowAction {
        void visit(OptionRow option, float y, boolean lowerHalf);
    }

    float updateHeight() {
        height = headerHeight() + new Layout().view + footerHeight();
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
        Layout layout = new Layout();
        height = headerHeight() + layout.view + footerHeight();
        GuiUtils.shadow(x, y, width, height, 14, dragging ? 116 : 100, dragging ? 54 : 44,
                GuiUtils.withAlpha(Theme.SHADOW, dragging ? 199 : 184));
        GuiUtils.roundedRect(x, y, width, height, 14, Theme.DARK_PANEL);
        if (searching) drawSearchHeader(mouseX, mouseY);
        else drawModuleHeader();

        updateScroll(layout.content, layout.view);
        scissor(x, layout.top, width, layout.view);
        if (searching) drawResults(layout.results, layout.top, layout.view, mouseX, mouseY);
        else drawOptions(layout, mouseX, mouseY);
        GuiUtils.endScissor();
        GuiUtils.scrollbar(x + width, layout.top, layout.view, layout.content, scroll, Theme.SCROLLBAR);
        drawFooter(mouseX, mouseY, layout.results.size());
        GuiUtils.stroke(x, y, width, height, 14, 1, dragging ? Theme.accent(128) : Theme.BORDER);
    }

    private float escapeWidth() {
        return TeraFont.mono(9).width("ESC") + 12;
    }

    private float escapeX() {
        return x + width - PADDING - escapeWidth();
    }

    private boolean overEscape(double mouseX, double mouseY) {
        return GuiUtils.contains(mouseX, mouseY, escapeX(), y + SEARCH_HEADER / 2 - 9, escapeWidth(), 18);
    }

    private void drawSearchHeader(double mouseX, double mouseY) {
        float center = y + SEARCH_HEADER / 2;
        GuiUtils.searchIcon(x + PADDING + 7.5f, center, 15, 15 * 0.09f, Theme.accent());
        float left = escapeX();
        float size = escapeWidth();
        GuiUtils.roundedRect(left, center - 9, size, 18, 5,
                overEscape(mouseX, mouseY) ? Theme.CONTROL_HOVER : Theme.ROW_HOVER);
        GuiUtils.stroke(left, center - 9, size, 18, 5, 1, Theme.SUBTLE_BORDER);
        TeraFont.mono(9).drawCentered("ESC", left + size / 2, center, 0x73ffffff);
        float searchLeft = x + PADDING + 15 + 11;
        search.setBounds(searchLeft, center - 10, left - 10 - searchLeft, 20);
        search.drawTextBox();
        GuiUtils.rect(x, y + SEARCH_HEADER - 1, width, 1, Theme.PANEL_BORDER);
    }

    private void drawResults(List<Module> results, float top, float view, double mouseX, double mouseY) {
        if (results.isEmpty()) {
            TeraFont.sans(13).drawCentered("no modules match \"" + search.getText().trim() + "\"",
                    x + width / 2, top + view / 2, Theme.COUNT);
            return;
        }
        RESULTS.draw(results, top, view, scroll, (module, row) -> drawResult(module, row, top, view, mouseX, mouseY));
    }

    private void drawResult(Module module, float row, float top, float view, double mouseX, double mouseY) {
        float left = x + RESULTS.inset;
        float rowWidth = width - 2 * RESULTS.inset;
        BooleanOption option = ModuleToggle.enabled(module);
        boolean enabled = option != null && option.get();
        boolean hovered = GuiUtils.contains(mouseX, mouseY, left, row, rowWidth, RESULTS.height)
                && GuiUtils.contains(mouseX, mouseY, x, top, width, view);
        if (selected == module) {
            GuiUtils.roundedRect(left, row, rowWidth, RESULTS.height, 9, Theme.accent(20));
            GuiUtils.stroke(left, row, rowWidth, RESULTS.height, 9, 1, Theme.accent(56));
        } else if (hovered) {
            GuiUtils.roundedRect(left, row, rowWidth, RESULTS.height, 9, Theme.ROW_HOVER);
        }
        float center = row + RESULTS.height / 2;
        int color = module.getCategory().getColor();
        if (enabled) GuiUtils.shadow(left + 10, center - 3, 6, 6, 3, 9, 0, color);
        GuiUtils.roundedRect(left + 10, center - 3, 6, 6, 3, color);
        float right = left + rowWidth - RESULTS.switchMargin;
        if (option != null) {
            float switchX = RESULTS.switchX(left, rowWidth);
            RESULTS.drawSwitch(switchX, center, option, enabled);
            right = switchX - 10;
        }
        TeraFont key = TeraFont.mono(10);
        String binding = ModuleRows.keyLabel(module);
        float badgeWidth = key.width(binding) + 12;
        GuiUtils.roundedRect(right - badgeWidth, center - 8, badgeWidth, 16, 5, Theme.ROW_HOVER);
        GuiUtils.stroke(right - badgeWidth, center - 8, badgeWidth, 16, 5, 1, Theme.SUBTLE_BORDER);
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

    private float switchX() {
        return x + width - PADDING - 32;
    }

    private void drawModuleHeader() {
        if (selected == null) return;
        float center = y + OPTIONS_HEADER / 2;
        int color = selected.getCategory().getColor();
        GuiUtils.shadow(x + PADDING, center - 3.5f, 7, 7, 3.5, 9, 0, color);
        GuiUtils.roundedRect(x + PADDING, center - 3.5f, 7, 7, 3.5, color);
        BooleanOption option = ModuleToggle.enabled(selected);
        float right = x + width - PADDING;
        if (option != null) {
            boolean enabled = option.get();
            RESULTS.drawSwitch(switchX(), center, option, enabled);
            right = switchX() - 9;
            TeraFont status = TeraFont.mono(10);
            String label = enabled ? "ENABLED" : "DISABLED";
            status.drawRight(label, right, center, enabled ? Theme.accent() : Theme.COUNT);
            right -= status.width(label);
        }
        float left = x + PADDING + 7 + 10;
        TeraFont title = TeraFont.sansBold(14.5f);
        left = title.drawMiddle(title.ellipsize(selected.getName(), right - left - 90), left, center, Theme.TEXT) + 10;
        TeraFont tag = TeraFont.mono(9);
        left = tag.drawMiddle(selected.getCategory().getName().toUpperCase(), left, center,
                GuiUtils.withAlpha(color, 255)) + 8;
        tag.drawMiddle("options", left, center, Theme.KEY_LABEL);
        GuiUtils.rect(x, y + OPTIONS_HEADER - 1, width, 1, Theme.PANEL_BORDER);
    }

    private void drawOptions(Layout layout, double mouseX, double mouseY) {
        if (layout.hasDescription) {
            TeraFont font = TeraFont.sans(11.5f);
            float row = layout.top + OPTIONS_PADDING - scroll;
            for (String line : layout.description) {
                font.drawMiddle(line, x + OPTIONS_INSET, row + LINE_HEIGHT / 2, 0x6bffffff);
                row += LINE_HEIGHT;
            }
        }
        boolean inside = GuiUtils.contains(mouseX, mouseY, x, layout.top, width, layout.view);
        layout.visitOptions((group, row, collapsed) -> {
            drawGroup(group, row, collapsed, inside && overGroup(mouseX, mouseY, row));
            return false;
        }, (option, row, lowerHalf) -> {
            if (row + option.height() >= layout.top && row <= layout.top + layout.view) {
                option.draw(x + OPTIONS_INSET, row, width - 2 * OPTIONS_INSET, mouseX, mouseY, lowerHalf);
            }
        });
    }

    private boolean overGroup(double mouseX, double mouseY, float row) {
        return GuiUtils.contains(mouseX, mouseY, x + OPTIONS_INSET - 6, row,
                width - 2 * OPTIONS_INSET + 12, GROUP_HEADER_HEIGHT);
    }

    private void drawGroup(PaletteGroup group, float row, boolean collapsed, boolean hovered) {
        float left = x + OPTIONS_INSET;
        if (hovered) {
            GuiUtils.roundedRect(left - 6, row, width - 2 * OPTIONS_INSET + 12, GROUP_HEADER_HEIGHT,
                    6, Theme.ROW_HOVER);
        }
        float center = row + GROUP_HEADER_HEIGHT / 2;
        drawArrow(left + 4, center, ClickGuiState.animate(group, !collapsed),
                collapsed ? 0x52ffffff : Theme.accent());
        left += 17;
        TeraFont title = TeraFont.monoBold(9);
        String name = group.name.toUpperCase();
        title.drawMiddle(name, left, center, collapsed ? 0x52ffffff : 0x80ffffff);
        left += title.width(name) + 9;
        TeraFont counter = TeraFont.mono(9);
        String count = group.rows.size() + (collapsed ? " hidden" : "");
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
        return x + width - PADDING - closeWidth();
    }

    private boolean overBack(double mouseX, double mouseY, float center) {
        return GuiUtils.contains(mouseX, mouseY, x + 9, center - 9, backWidth(), 18);
    }

    private boolean overClose(double mouseX, double mouseY, float center) {
        return GuiUtils.contains(mouseX, mouseY, closeX(), center - 9, closeWidth(), 18);
    }

    private void drawFooter(double mouseX, double mouseY, int matches) {
        float top = y + height - footerHeight();
        GuiUtils.rect(x, top, width, 1, Theme.PANEL_BORDER);
        float center = top + footerHeight() / 2;
        TeraFont font = TeraFont.mono(10);
        if (searching) {
            font.drawMiddle("click a module for its options · drag to move", x + PADDING, center, Theme.COUNT);
            font.drawRight(matches + " matches", x + width - PADDING, center, Theme.accent());
            return;
        }
        if (overBack(mouseX, mouseY, center)) {
            GuiUtils.roundedRect(x + 9, center - 9, backWidth(), 18, 5, Theme.CONTROL_HOVER);
        }
        font.drawMiddle(BACK, x + PADDING, center, Theme.COUNT);
        float left = closeX();
        float size = closeWidth();
        GuiUtils.roundedRect(left, center - 9, size, 18, 5,
                overClose(mouseX, mouseY, center) ? Theme.CONTROL_HOVER : Theme.ROW_HOVER);
        GuiUtils.stroke(left, center - 9, size, 18, 5, 1, Theme.SUBTLE_BORDER);
        font.drawCentered(CLOSE, left + size / 2, center, 0x80ffffff);
    }

    @Override
    protected boolean isDragRegion(double mouseX, double mouseY) {
        return GuiUtils.contains(mouseX, mouseY, x, y, width, headerHeight())
                || GuiUtils.contains(mouseX, mouseY, x, y + height - footerHeight(), width, footerHeight());
    }

    private boolean overSwitch(double mouseX, double mouseY) {
        return GuiUtils.contains(mouseX, mouseY, switchX(), y + OPTIONS_HEADER / 2 - 9, 32, 18);
    }

    @Override
    protected boolean isControl(double mouseX, double mouseY) {
        if (searching) return overEscape(mouseX, mouseY) || search.contains(mouseX, mouseY);
        float center = y + height - footerHeight() / 2;
        if (selected != null && ModuleToggle.enabled(selected) != null && overSwitch(mouseX, mouseY)) return true;
        return overBack(mouseX, mouseY, center) || overClose(mouseX, mouseY, center);
    }

    @Override
    protected void handleClick(double mouseX, double mouseY, int button) {
        Layout layout = new Layout();
        if (GuiUtils.contains(mouseX, mouseY, x, y, width, headerHeight())) {
            if (searching) {
                if (overEscape(mouseX, mouseY)) close();
                else search.click(mouseX, mouseY, button);
            } else {
                BooleanOption option = selected == null ? null : ModuleToggle.enabled(selected);
                if (button == 0 && option != null && overSwitch(mouseX, mouseY)) option.set(!option.get());
            }
            return;
        }
        if (searching) {
            if (GuiUtils.contains(mouseX, mouseY, x, layout.top, width, layout.view)) {
                RESULTS.click(this, layout.results, layout.top, mouseX, mouseY, button);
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
        if (!GuiUtils.contains(mouseX, mouseY, x, layout.top, width, layout.view)) {
            blurRows();
            return;
        }
        layout.visitOptions((group, row, collapsed) -> {
            if (button != 0 || !overGroup(mouseX, mouseY, row)) return false;
            ClickGuiState.toggleGroup(selected, group.name);
            return true;
        }, (option, row, lowerHalf) ->
                option.mouseClicked(x + OPTIONS_INSET, row, width - 2 * OPTIONS_INSET, mouseX, mouseY, button));
    }

    public boolean keyTyped(char typed, int keyCode) {
        if (!open) return false;
        if (searching) {
            if (!search.isFocused()) return false;
            search.textboxKeyTyped(typed, keyCode);
            resetScroll();
            return true;
        }
        for (PaletteGroup group : groups) {
            if (ClickGuiState.isCollapsed(selected, group.name)) continue;
            for (OptionRow row : group.rows) {
                if (row.keyTyped(typed, keyCode)) return true;
            }
        }
        return false;
    }
}
