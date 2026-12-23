package opentera.module.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import opentera.config.BooleanOption;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.module.Modules;
import opentera.render.GuiUtils;
import opentera.render.font.TeraFont;
import opentera.ui.ClickGuiScreen;
import opentera.ui.Theme;
import opentera.ui.Widget;

public class ModuleListWidget extends Widget {
    private final BooleanOption showWatermark;
    private final BooleanOption showModules;

    public ModuleListWidget(BooleanOption showWatermark, BooleanOption showModules) {
        this.showWatermark = showWatermark;
        this.showModules = showModules;
    }

    @Override
    public String name() {
        return "ModuleList";
    }

    private boolean leftAligned() {
        return position().getAnchor().getX() < 0.5f;
    }

    private List<ModuleListEntry> entries() {
        if (!showModules.get()) return Collections.emptyList();
        TeraFont names = TeraFont.sans(12.5f);
        TeraFont suffixes = TeraFont.mono(10);
        List<ModuleListEntry> entries = new ArrayList<>();
        for (Module module : Modules.all()) {
            BooleanOption enabled = ModuleToggle.enabled(module);
            if (enabled == null || !enabled.get()) continue;
            BooleanOption visible = ModuleToggle.visible(module);
            if (visible != null && !visible.get()) continue;
            String suffix = module.getSuffix();
            if (suffix != null && suffix.isEmpty()) suffix = null;
            float width = 10 + names.width(module.getName()) + 11 + (suffix == null ? 0 : 8 + suffixes.width(suffix));
            entries.add(new ModuleListEntry(module.getName(), suffix, width));
        }
        entries.sort(new ModuleListOrder());
        return entries;
    }

    private float watermarkWidth() {
        return 26 + TeraFont.sansBold(13).width("tera") + 9
                + TeraFont.monoBold(9).width(ClickGuiScreen.versionLabel()) + 11;
    }

    private float watermarkHeight() {
        return 14 + Math.max(6, Math.max(TeraFont.sansBold(13).height(), TeraFont.monoBold(9).height()));
    }

    private float rowHeight() {
        return 8 + Math.max(TeraFont.sans(12.5f).height(), TeraFont.mono(10).height());
    }

    private float width(List<ModuleListEntry> entries) {
        float width = showWatermark.get() ? watermarkWidth() : 0;
        for (ModuleListEntry entry : entries) width = Math.max(width, entry.width());
        return width;
    }

    @Override
    public float width() {
        return width(entries());
    }

    @Override
    public float height() {
        float listHeight = entries().size() * rowHeight();
        if (!showWatermark.get()) return listHeight;
        return watermarkHeight() + (listHeight == 0 ? 0 : 7 + listHeight);
    }

    @Override
    public void draw(float x, float y) {
        List<ModuleListEntry> entries = entries();
        float width = width(entries);
        float listHeight = entries.size() * rowHeight();
        boolean bottom = position().getAnchor().getY() > 0.5f;
        if (showWatermark.get()) {
            drawWatermark(x, bottom && listHeight > 0 ? y + listHeight + 7 : y, width);
            if (!bottom) y = y + watermarkHeight() + 7;
        }
        drawList(x, y, width, entries, bottom);
    }

    private void drawWatermark(float x, float y, float width) {
        float w = watermarkWidth();
        float h = watermarkHeight();
        float left = leftAligned() ? x : x + width - w;
        float center = y + h / 2;
        panel(left, y, w, h);
        float dot = left + 11;
        GuiUtils.shadow(dot, center - 3, 6, 6, 3, 9, 0, Theme.accent(204));
        GuiUtils.roundedRect(dot, center - 3, 6, 6, 3, Theme.accent());
        TeraFont title = TeraFont.sansBold(13);
        float textX = dot + 6 + 9;
        title.drawMiddle("tera", textX, center, Theme.TEXT);
        textX += title.width("tera") + 9;
        TeraFont.monoBold(9).drawMiddle(ClickGuiScreen.versionLabel(), textX, center, Theme.COUNT);
    }

    private void drawList(float x, float y, float width, List<ModuleListEntry> entries, boolean bottom) {
        if (entries.isEmpty()) return;
        float height = rowHeight();
        boolean left = leftAligned();
        float stripe = left ? x : x + width - 2;
        int count = entries.size();
        for (int i = 0; i < count; i++) {
            int index = bottom ? count - 1 - i : i;
            ModuleListEntry entry = entries.get(index);
            float top = y + i * height;
            drawEntry(entry, left ? x : x + width - entry.width(), top, height, left);
            float progress = count > 1 ? (float) index / (count - 1) : 0;
            GuiUtils.rect(stripe, top, 2, height, GuiUtils.blend(Theme.accent(), Theme.WHITE, progress * 0.45f));
        }
        GuiUtils.rect(left ? x : x + width - 5, y, 5, count * height, Theme.accent(20));
        GuiUtils.rect(left ? x : x + width - 3, y, 3, count * height, Theme.accent(36));
    }

    private void drawEntry(ModuleListEntry entry, float x, float y, float height, boolean left) {
        float center = y + height / 2;
        if (!hidesBackground()) GuiUtils.rect(x, y, entry.width(), height, Theme.PANEL);
        TeraFont font = TeraFont.sans(12.5f);
        float textX = x + (left ? 11 : 10);
        font.drawMiddle(entry.name(), textX, center + 1, 0x8c000000);
        font.drawMiddle(entry.name(), textX, center, Theme.TEXT);
        if (entry.suffix() != null) {
            float right = x + entry.width() - (left ? 10 : 11);
            TeraFont.mono(10).drawRight(entry.suffix(), right, center, Theme.COUNT);
        }
    }
}

final class ModuleListOrder implements Comparator<ModuleListEntry> {
    @Override
    public int compare(ModuleListEntry first, ModuleListEntry second) {
        int byWidth = Float.compare(second.width(), first.width());
        return byWidth != 0 ? byWidth : first.name().compareTo(second.name());
    }
}
