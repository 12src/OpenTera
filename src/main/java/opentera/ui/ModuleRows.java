package opentera.ui;

import java.util.List;
import opentera.config.BooleanOption;
import opentera.config.KeybindOption;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.render.GuiUtils;

enum ModuleRows {
    CATEGORY(6, 31, 8, 28, 16),
    SEARCH(7, 34, 10, 32, 18);

    private static final float GAP = 2;
    final float inset;
    final float height;
    final float switchMargin;
    private final float switchWidth;
    private final float switchHeight;

    ModuleRows(float inset, float height, float switchMargin, float switchWidth, float switchHeight) {
        this.inset = inset;
        this.height = height;
        this.switchMargin = switchMargin;
        this.switchWidth = switchWidth;
        this.switchHeight = switchHeight;
    }

    static String keyLabel(Module module) {
        KeybindOption binding = ModuleToggle.keybind(module);
        return binding == null || binding.getKeys().isEmpty() ? "—" : binding.getText();
    }

    float contentHeight(int count) {
        return count == 0 ? 0 : 2 * inset + count * height + (count - 1) * GAP;
    }

    float switchX(float left, float width) {
        return left + width - switchMargin - switchWidth;
    }

    void drawSwitch(float left, float center, BooleanOption option, boolean enabled) {
        GuiUtils.toggle(left, center - switchHeight / 2, switchWidth, switchHeight, switchHeight - 4, 2,
                ClickGuiState.animate(option, enabled), Theme.SWITCH_OFF, Theme.accent(), Theme.WHITE);
    }

    interface DrawRow {
        void draw(Module module, float y);
    }

    void draw(List<Module> modules, float top, float view, float scroll, DrawRow renderer) {
        float row = top + inset - scroll;
        for (Module module : modules) {
            if (row + height >= top && row <= top + view) renderer.draw(module, row);
            row += height + GAP;
        }
    }

    void click(GuiWindow window, List<Module> modules, float top, double mouseX, double mouseY, int button) {
        float left = window.x + inset;
        float width = window.width - 2 * inset;
        float row = top + inset - window.scroll;
        for (Module module : modules) {
            if (GuiUtils.contains(mouseX, mouseY, left, row, width, height)) {
                BooleanOption option = ModuleToggle.enabled(module);
                if (option != null && GuiUtils.contains(mouseX, mouseY, switchX(left, width),
                        row + height / 2 - switchHeight / 2, switchWidth, switchHeight)) {
                    if (button == 0) option.set(!option.get());
                } else if (button == 0 || button == 1) {
                    ClickGuiState.showModule(module);
                }
                return;
            }
            row += height + GAP;
        }
    }
}
