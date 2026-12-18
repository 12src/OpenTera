package opentera.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import opentera.util.InputUtils;
import org.lwjgl.input.Keyboard;

public class KeybindOption {
    private static final String MOUSE = "MOUSE";
    private static final Map<String, String> SHORT_NAMES = new HashMap<>();

    static {
        SHORT_NAMES.put("LSHIFT", "LS");
        SHORT_NAMES.put("RSHIFT", "RS");
        SHORT_NAMES.put("LCONTROL", "LC");
        SHORT_NAMES.put("RCONTROL", "RC");
        SHORT_NAMES.put("LMENU", "LA");
        SHORT_NAMES.put("RMENU", "RA");
        SHORT_NAMES.put("LMETA", "LW");
        SHORT_NAMES.put("RMETA", "RW");
        SHORT_NAMES.put("LWIN", "LW");
        SHORT_NAMES.put("RWIN", "RW");
    }

    private final String name;
    private final int preset;
    private final String description;
    private List<Integer> keys;
    private String text;

    public KeybindOption(String name, int preset, String description) {
        this.name = name;
        this.preset = preset;
        this.description = description;
        set(preset);
    }

    private void update(List<Integer> keys) {
        this.keys = keys;
        this.text = format(keys, false);
    }

    public void set(List<Integer> keys) {
        update(new ArrayList<>(keys));
    }

    public void set(int key) {
        update(key == 0 ? Collections.emptyList() : Collections.singletonList(key));
    }

    public boolean isDown() {
        return isDown(keys);
    }

    public static boolean isDown(List<Integer> keys) {
        if (keys.isEmpty()) return false;
        for (int code : keys) {
            if (!InputUtils.isDown(code)) return false;
        }
        return true;
    }

    public static boolean sameKeys(List<Integer> first, List<Integer> second) {
        return new HashSet<>(first).equals(new HashSet<>(second));
    }

    public static String format(List<Integer> keys, boolean abbreviated) {
        StringBuilder result = new StringBuilder();
        for (int code : keys) {
            if (result.length() > 0) result.append('+');
            String name = keyName(code);
            result.append(abbreviated ? SHORT_NAMES.getOrDefault(name, name) : name);
        }
        return result.toString();
    }

    public static String keyName(int code) {
        if (code < 0) return MOUSE + (code + 101);
        String name = Keyboard.getKeyName(code);
        return name == null ? String.valueOf(code) : name;
    }

    public void parse(String text) {
        if (text == null) set(preset);
        else update(parseKeys(text));
    }

    public static List<Integer> parseKeys(String text) {
        List<Integer> keys = new ArrayList<>();
        for (String part : text.toUpperCase(Locale.ROOT).split("\\+")) {
            int code = parseKey(part.trim());
            if (code != 0 && !keys.contains(code)) keys.add(code);
        }
        return keys;
    }

    public static int parseKey(String part) {
        if (part.startsWith(MOUSE)) return parseMouse(part.substring(MOUSE.length()));
        int index = Keyboard.getKeyIndex(part);
        if (index != 0) return index;
        try {
            int code = Integer.parseInt(part);
            return code > 0 && code < 256 ? code : 0;
        } catch (NumberFormatException invalid) {
            return 0;
        }
    }

    private static int parseMouse(String part) {
        try {
            int button = Integer.parseInt(part);
            return button > 0 && button <= 16 ? button - 101 : 0;
        } catch (NumberFormatException invalid) {
            return 0;
        }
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

    public List<Integer> getKeys() {
        return keys;
    }

    public String getText() {
        return text;
    }
}
