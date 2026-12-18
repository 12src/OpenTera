package opentera.config;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

public class ColorOption {
    private final String name;
    private final int preset;
    private final String description;
    private final List<IntConsumer> observers = new ArrayList<>();
    private int value;

    public ColorOption(String name, int preset, String description) {
        this.name = name;
        this.preset = preset;
        this.description = description;
        this.value = preset;
    }

    public int get() {
        return value;
    }

    public void set(int next) {
        if (value == next) return;
        value = next;
        observers.forEach(observer -> observer.accept(next));
    }

    public void observe(IntConsumer observer) {
        observers.add(observer);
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

    public String getName() {
        return name;
    }

    public int getPreset() {
        return preset;
    }

    public String getDescription() {
        return description;
    }
}
