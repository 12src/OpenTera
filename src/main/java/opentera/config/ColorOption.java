package opentera.config;

public class ColorOption extends IntValueOption {
    public ColorOption(String name, int preset, String description) {
        super(OptionType.COLOR, name, preset, description);
    }

    public static String toHex(int argb) {
        int alpha = argb >>> 24;
        String rgb = String.format("%06X", argb & 0xFFFFFF);
        return alpha == 255 ? "#" + rgb : String.format("#%02X%s", alpha, rgb);
    }

    public static int parseHex(String hex, int fallback) {
        if (hex == null) return fallback;
        String digits = hex.startsWith("#") ? hex.substring(1) : hex;
        if (digits.length() != 6 && digits.length() != 8) return fallback;

        long color = 0;
        for (int i = 0; i < digits.length(); i++) {
            int digit = Character.digit(digits.charAt(i), 16);
            if (digit < 0) return fallback;
            color = color << 4 | digit;
        }
        return (int) (digits.length() == 6 ? color | 0xFF000000L : color);
    }
}
