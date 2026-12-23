package opentera.ui;

import opentera.config.ColorOption;
import opentera.render.GuiUtils;

public final class Theme {
    static final float PANEL_MARGIN = 40;
    static final float SCROLL_STEP = 40;

    public static final int DEFAULT_ACCENT = 0xff35d0c2;
    public static final int PANEL = 0xb811131a;
    public static final int DARK_PANEL = 0xb80f1117;
    public static final int PANEL_BORDER = 0x14ffffff;
    public static final int SHADOW = 0x80000000;
    public static final int BORDER = 0x1fffffff;
    public static final int INPUT_BACKGROUND = 0x4d000000;
    public static final int INPUT_BORDER = 0x1cffffff;
    static final int SUBTLE_BORDER = 0x1affffff;
    static final int STRONG_BORDER = 0x24ffffff;
    static final int DIVIDER = 0x12ffffff;
    static final int ROW_ENABLED = 0x09ffffff;
    static final int ROW_HOVER = 0x0fffffff;
    static final int CONTROL_HOVER = 0x1affffff;
    static final int SWITCH_OFF = 0x21ffffff;
    static final int SCROLLBAR = 0x21ffffff;

    public static final int TEXT = 0xfff4f7fb;
    public static final int COUNT = 0x61ffffff;
    public static final int WHITE = 0xffffffff;
    public static final int LIGHT_GRAY = 0xffeef1f6;
    public static final int GRAY = 0xffdce1ea;
    static final int MUTED_TEXT = 0xffb9bec9;
    static final int KEY_LABEL = 0x47ffffff;

    private static ColorOption accent;

    private Theme() {
    }

    public static void setAccentOption(ColorOption option) {
        accent = option;
    }

    public static int accent() {
        return accent == null ? DEFAULT_ACCENT : accent.get();
    }

    public static int accent(int alpha) {
        return GuiUtils.withAlpha(accent(), alpha);
    }
}
