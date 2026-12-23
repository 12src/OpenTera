package opentera.ui;

import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;
import opentera.config.BooleanOption;
import opentera.config.ButtonOption;
import opentera.config.ColorOption;
import opentera.config.DoubleOption;
import opentera.config.EnumOption;
import opentera.config.IntOption;
import opentera.config.KeybindOption;
import opentera.config.Option;
import opentera.config.StringOption;
import opentera.render.GuiUtils;
import opentera.render.font.TeraFont;

public final class OptionRow {
    private static final float CONTROL_WIDTH = 230;
    private static final float HELP_GAP = 6;
    private static final float HELP_SIZE = 13;

    private final GuiWindow window;
    private final String name;
    private final String description;
    private final Control control;

    private OptionRow(GuiWindow window, Option option, Control control) {
        this.window = window;
        this.name = option.getName();
        this.description = option.getDescription() == null ? "" : option.getDescription();
        this.control = control;
    }

    static OptionRow of(GuiWindow window, Option option) {
        switch (option.getType()) {
            case BOOLEAN:
                return new OptionRow(window, option, new Toggle((BooleanOption) option));
            case BUTTON:
                return new OptionRow(window, option, new Button((ButtonOption) option));
            case COLOR:
                return new OptionRow(window, option, new Swatch(window, (ColorOption) option));
            case DOUBLE:
                DoubleOption decimal = (DoubleOption) option;
                return new OptionRow(window, option, new Slider(decimal.getMin(), decimal.getMax(), decimal.getStep(),
                        decimal::get, decimal::set, decimal::format));
            case INT:
                IntOption integer = (IntOption) option;
                return new OptionRow(window, option, new Slider(integer.getMin(), integer.getMax(), 1, integer::get,
                        value -> integer.set((int) Math.round(value)),
                        value -> integer.format((int) Math.round(value))));
            case ENUM:
                return new OptionRow(window, option, new Choices((EnumOption) option));
            case KEYBIND:
                return new OptionRow(window, option, new Keybind((KeybindOption) option));
            case STRING:
                return new OptionRow(window, option, new TextInput((StringOption) option));
            default:
                return null;
        }
    }

    public float height() {
        return Math.max(18, control.height());
    }

    public void draw(float x, float y, float width, double mouseX, double mouseY, boolean lowerHalf) {
        float center = y + height() / 2;
        float left = x + 16;
        TeraFont label = TeraFont.sans(12);
        float labelWidth = label.width(name);
        boolean pinned = ClickGuiState.pinnedRow == this;
        boolean hovered = GuiUtils.contains(mouseX, mouseY, left, y, labelWidth + HELP_GAP + HELP_SIZE, height());
        label.drawMiddle(name, left, center, Theme.GRAY);

        float helpX = left + labelWidth + HELP_GAP;
        boolean highlight = pinned || hovered;
        GuiUtils.roundedRect(helpX, center - 6.5f, HELP_SIZE, HELP_SIZE, 6.5,
                highlight ? Theme.accent(41) : Theme.ROW_HOVER);
        GuiUtils.stroke(helpX, center - 6.5f, HELP_SIZE, HELP_SIZE, 6.5, 1,
                highlight ? Theme.accent(128) : Theme.STRONG_BORDER);
        TeraFont.monoBold(9).drawCentered("?", helpX + 6.5f, center, highlight ? Theme.accent() : 0x6bffffff);
        if (!description.isEmpty() && (hovered || pinned)) {
            Tooltip tooltip = new Tooltip(description, window.screenX(left - 6),
                    window.screenY(lowerHalf ? y - 9 : y + height() + 9), lowerHalf);
            if (hovered) ClickGuiState.hoverTooltip = tooltip;
            else ClickGuiState.pinnedTooltip = tooltip;
        }
        control.draw(x + width - CONTROL_WIDTH, center, CONTROL_WIDTH, mouseX, mouseY);
    }

    public void mouseClicked(float x, float y, float width, double mouseX, double mouseY, int button) {
        float center = y + height() / 2;
        float helpX = x + 16 + TeraFont.sans(12).width(name) + HELP_GAP;
        if (button == 0 && !description.isEmpty()
                && GuiUtils.contains(mouseX, mouseY, helpX, center - 6.5f, HELP_SIZE, HELP_SIZE)) {
            ClickGuiState.pinnedRow = ClickGuiState.pinnedRow == this ? null : this;
            return;
        }
        control.mouseClicked(x + width - CONTROL_WIDTH, center, CONTROL_WIDTH,
                mouseX, mouseY, button);
    }

    public boolean keyTyped(char typed, int keyCode) {
        return control.keyTyped(typed, keyCode);
    }

    public void blur() {
        control.blur();
    }

    public static void releaseSlider() {
        Slider.dragging = null;
    }

    public static boolean isDraggingSlider() {
        return Slider.dragging != null;
    }

    private abstract static class Control {
        abstract float height();

        abstract void draw(float left, float center, float available, double mouseX, double mouseY);

        abstract void mouseClicked(float left, float center, float available, double mouseX, double mouseY, int button);

        boolean keyTyped(char typed, int keyCode) {
            return false;
        }

        void blur() {
        }
    }

    private static final class Toggle extends Control {
        private final BooleanOption option;

        public Toggle(BooleanOption option) {
            this.option = option;
        }

        @Override float height() { return 16; }

        @Override
        void draw(float left, float center, float available, double mouseX, double mouseY) {
            float right = left + available;
            GuiUtils.toggle(right - 28, center - 8, 28, 16, 12, 2, ClickGuiState.animate(option, option.get()),
                    Theme.SWITCH_OFF, Theme.accent(), Theme.WHITE);
        }

        @Override
        void mouseClicked(float left, float center, float available, double mouseX, double mouseY, int button) {
            float right = left + available;
            if (button == 0 && GuiUtils.contains(mouseX, mouseY, right - 28, center - 8, 28, 16)) {
                option.set(!option.get());
            }
        }
    }

    private static final class Button extends Control {
        private final ButtonOption option;

        public Button(ButtonOption option) {
            this.option = option;
        }

        @Override float height() { return 30; }

        @Override
        void draw(float left, float center, float available, double mouseX, double mouseY) {
            float x = left + available - 62;
            boolean hovered = GuiUtils.contains(mouseX, mouseY, x, center - 15, 62, 30);
            GuiUtils.roundedRect(x, center - 15, 62, 30, 8, Theme.accent(hovered ? 41 : 20));
            GuiUtils.stroke(x, center - 15, 62, 30, 8, 1, hovered ? Theme.accent() : Theme.accent(102));
            TeraFont.sans(11.5f).drawCentered("Open", x + 31, center, Theme.accent());
        }

        @Override
        void mouseClicked(float left, float center, float available, double mouseX, double mouseY, int button) {
            float x = left + available - 62;
            if (button == 0 && GuiUtils.contains(mouseX, mouseY, x, center - 15, 62, 30)) {
                option.click();
            }
        }
    }

    private static final class Swatch extends Control {
        private final GuiWindow window;
        private final ColorOption option;

        public Swatch(GuiWindow window, ColorOption option) {
            this.window = window;
            this.option = option;
        }

        @Override float height() { return 22; }

        @Override
        void draw(float left, float center, float available, double mouseX, double mouseY) {
            float x = left + available - 22;
            GuiUtils.shadow(x, center - 11, 22, 22, 6, 10, 0, GuiUtils.withAlpha(option.get(), 153));
            GuiUtils.roundedRect(x, center - 11, 22, 22, 6, option.get());
            GuiUtils.stroke(x, center - 11, 22, 22, 6, 1, 0x33ffffff);
            TeraFont.mono(11.5f).drawRight(ColorOption.toHex(option.get()), x - 10, center, 0x99ffffff);
        }

        @Override
        void mouseClicked(float left, float center, float available, double mouseX, double mouseY, int button) {
            if (button != 0) return;
            float x = left + available - 22;
            if (GuiUtils.contains(mouseX, mouseY, x, center - 11, 22, 22)) {
                ClickGuiState.colorPicker = new ColorPicker(option,
                        window.screenX(x), window.screenY(center + 11 + 6));
            }
        }
    }

    private static final class Keybind extends Control {
        private final KeybindOption option;

        public Keybind(KeybindOption option) {
            this.option = option;
        }

        @Override float height() { return 30; }

        private String label() {
            if (ClickGuiState.keyCapture.isCapturing(option)) return ClickGuiState.keyCapture.getDisplayText();
            return option.getKeys().isEmpty() ? "—" : option.getText();
        }

        private float buttonWidth(float width) {
            return Math.min(width, Math.max(62, TeraFont.mono(11.5f).width(label()) + 30));
        }

        @Override
        void draw(float left, float center, float available, double mouseX, double mouseY) {
            boolean capturing = ClickGuiState.keyCapture.isCapturing(option);
            float width = buttonWidth(available);
            float x = left + available - width;
            boolean hovered = !capturing && GuiUtils.contains(mouseX, mouseY, x, center - 15, width, 30);
            GuiUtils.roundedRect(x, center - 15, width, 30, 8, hovered ? Theme.CONTROL_HOVER : 0x0dffffff);
            if (capturing) {
                GuiUtils.stroke(x - 3, center - 18, width + 6, 36, 11, 3, Theme.accent(46));
                GuiUtils.stroke(x, center - 15, width, 30, 8, 1, Theme.accent());
            } else {
                GuiUtils.stroke(x, center - 15, width, 30, 8, 1, Theme.BORDER);
            }
            TeraFont font = TeraFont.mono(11.5f);
            font.drawCentered(font.ellipsize(label(), width - 10), x + width / 2, center,
                    capturing ? Theme.accent() : 0xffe9edf3);
        }

        @Override
        void mouseClicked(float left, float center, float available, double mouseX, double mouseY, int button) {
            if (button != 0) return;
            float width = buttonWidth(available);
            float x = left + available - width;
            if (GuiUtils.contains(mouseX, mouseY, x, center - 15, width, 30)) {
                ClickGuiState.keyCapture.start(option, option::set);
            }
        }
    }

    private static final class Choices extends Control {
        private final EnumOption option;

        public Choices(EnumOption option) {
            this.option = option;
        }

        @Override float height() { return 27; }

        private float choiceWidth(float width) {
            int count = Math.max(1, option.getValues().size());
            return (width - 5 * (count - 1)) / count;
        }

        @Override
        void draw(float left, float center, float available, double mouseX, double mouseY) {
            List<String> choices = option.getValues();
            float width = choiceWidth(available);
            TeraFont font = TeraFont.sans(10.5f);
            for (int i = 0; i < choices.size(); i++) {
                float x = left + i * (width + 5);
                boolean selected = i == option.get();
                boolean hovered = !selected && GuiUtils.contains(mouseX, mouseY, x, center - 13.5f, width, 27);
                GuiUtils.roundedRect(x, center - 13.5f, width, 27, 7,
                        selected ? Theme.accent(31) : hovered ? Theme.CONTROL_HOVER : 0x0affffff);
                GuiUtils.stroke(x, center - 13.5f, width, 27, 7, 1,
                        selected ? Theme.accent(115) : Theme.PANEL_BORDER);
                font.drawCentered(font.ellipsize(choices.get(i), width - 10), x + width / 2, center,
                        selected ? Theme.accent() : 0x8cffffff);
            }
        }

        @Override
        void mouseClicked(float left, float center, float available, double mouseX, double mouseY, int button) {
            if (button != 0) return;
            float width = choiceWidth(available);
            for (int i = 0; i < option.getValues().size(); i++) {
                float x = left + i * (width + 5);
                if (GuiUtils.contains(mouseX, mouseY, x, center - 13.5f, width, 27)) {
                    option.set(i);
                    return;
                }
            }
        }
    }

    private static final class Slider extends Control {
        private static Slider dragging;
        private final double min;
        private final double max;
        private final double step;
        private final DoubleSupplier value;
        private final DoubleConsumer set;
        private final DoubleFunction<String> format;

        private Slider(double min, double max, double step, DoubleSupplier value, DoubleConsumer set,
                DoubleFunction<String> format) {
            this.min = min;
            this.max = max;
            this.step = step <= 0 ? 1 : step;
            this.value = value;
            this.set = set;
            this.format = format;
        }

        @Override float height() { return 15; }

        private float trackWidth(float width, String label) {
            return width - 10 - Math.max(38, TeraFont.mono(11.5f).width(label));
        }

        private void drag(float x, float width, double mouseX) {
            double fraction = GuiUtils.clamp((mouseX - x) / width, 0, 1);
            double raw = min + fraction * (max - min);
            double snapped = GuiUtils.clamp(Math.round((raw - min) / step) * step + min, min, max);
            double precision = Math.pow(10, Math.max(0, (int) Math.round(-Math.log10(step))));
            double next = Math.round(snapped * precision) / precision;
            if (Math.abs(next - value.getAsDouble()) > 1e-9) set.accept(next);
        }

        @Override
        void draw(float left, float center, float available, double mouseX, double mouseY) {
            // The label fixes the track width for this frame, even if the drag changes its value.
            String label = format.apply(value.getAsDouble());
            float track = trackWidth(available, label);
            if (dragging == this) drag(left, track, mouseX);
            float fraction = (float) GuiUtils.clamp((value.getAsDouble() - min) / (max - min), 0, 1);
            GuiUtils.roundedRect(left, center - 2.5f, track, 5, 2.5, Theme.SWITCH_OFF);
            GuiUtils.roundedRect(left, center - 2.5f, track * fraction, 5, 2.5, Theme.accent());
            GuiUtils.roundedRect(left + track * fraction - 7.5f, center - 7.5f, 15, 15, 7.5, Theme.WHITE);
            TeraFont.mono(11.5f).drawRight(label, left + available, center, Theme.accent());
        }

        @Override
        void mouseClicked(float left, float center, float available, double mouseX, double mouseY, int button) {
            if (button != 0) return;

            float track = trackWidth(available, format.apply(value.getAsDouble()));
            if (!GuiUtils.contains(mouseX, mouseY, left - 4, center - 9, track + 8, 18)) return;
            dragging = this;
            drag(left, track, mouseX);
        }
    }

    private static final class TextInput extends Control {
        private final StringOption option;
        private final TeraTextField field = new TeraTextField(TeraFont.sans(11.5f), 128);

        private TextInput(StringOption option) {
            this.option = option;
            field.setText(option.get() == null ? "" : option.get());
        }

        @Override float height() { return 30; }

        @Override
        void draw(float left, float center, float available, double mouseX, double mouseY) {
            float top = center - 15;
            GuiUtils.roundedRect(left, top, available, 30, 8, Theme.INPUT_BACKGROUND);
            GuiUtils.stroke(left, top, available, 30, 8, 1, field.isFocused() ? Theme.accent(128) : Theme.INPUT_BORDER);
            field.setBounds(left + 10, top, available - 20, 30);
            field.drawTextBox();
        }

        @Override
        void mouseClicked(float left, float center, float available, double mouseX, double mouseY, int button) {
            field.click(mouseX, mouseY, button);
        }

        @Override
        boolean keyTyped(char typed, int keyCode) {
            if (!field.isFocused() || !field.textboxKeyTyped(typed, keyCode)) return false;
            String text = field.getText();
            if (!text.equals(option.get())) option.set(text);
            return true;
        }

        @Override
        void blur() {
            field.setFocused(false);
        }
    }
}
