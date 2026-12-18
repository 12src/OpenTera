package opentera.ui;

import opentera.config.ColorOption;
import opentera.util.GuiUtils;

public final class Theme {
    public static final float BASE_WIDTH = 1420;
    public static final float BASE_HEIGHT = 820;
    public static final float MAX_WIDTH = 1920;
    public static final float MAX_HEIGHT = 1080;
    public static final float PANEL_MARGIN = 40;
    public static final float PANEL_TOP = 82;
    public static final float PANEL_GAP = 16;
    public static final float PANEL_WIDTH = 260;
    public static final float PALETTE_WIDTH = 486;
    public static final float WINDOW_MARGIN = 8;
    public static final float MIN_VISIBLE_HEIGHT = 44;
    public static final float BOTTOM_MARGIN = 52;
    public static final float PANEL_RADIUS = 12;
    public static final float SEARCH_FONT_SIZE = 14;
    public static final float ROW_RADIUS = 8;
    public static final float LABEL_GAP = 9;
    public static final float OPTION_CONTROL_WIDTH = 230;
    public static final float TOOLTIP_WIDTH = 252;
    public static final float PALETTE_PADDING = 15;
    public static final float OPTION_GAP = 12;
    public static final float GROUP_HEADER_HEIGHT = 16;
    public static final float MAX_OPTIONS_HEIGHT = 360;
    public static final float MAX_SEARCH_HEIGHT = 300;
    public static final long ANIMATION_MILLIS = 180;
    public static final float SCROLL_STEP = 40;
    public static final float SCROLL_MILLIS = 80;

    public static final int DEFAULT_ACCENT = 0xff35d0c2;
    public static final int PANEL = 0xb811131a;
    public static final int DARK_PANEL = 0xb80f1117;
    public static final int DARK_SURFACE = 0xf708090d;
    public static final int PANEL_BORDER = 0x14ffffff;
    public static final int DIVIDER = 0x12ffffff;
    public static final int TEXT = 0xfff4f7fb;
    public static final int MUTED_TEXT = 0xffb9bec9;
    public static final int COUNT = 0x61ffffff;
    public static final int KEY_LABEL = 0x47ffffff;
    public static final int ROW_ENABLED = 0x09ffffff;
    public static final int ROW_HOVER = 0x0fffffff;
    public static final int SWITCH_OFF = 0x21ffffff;
    public static final int SCROLLBAR = 0x21ffffff;
    public static final int WHITE = 0xffffffff;
    public static final int SHADOW = 0x80000000;
    public static final int BLACK_4D = 0x4d000000;
    public static final int LIGHT_GRAY = 0xffeef1f6;
    public static final int GRAY = 0xffdce1ea;
    public static final int WHITE_0A = 0x0affffff;
    public static final int WHITE_1A = 0x1affffff;
    public static final int WHITE_1C = 0x1cffffff;
    public static final int WHITE_1F = 0x1fffffff;
    public static final int WHITE_24 = 0x24ffffff;
    public static final int WHITE_B8 = 0xb8ffffff;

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
