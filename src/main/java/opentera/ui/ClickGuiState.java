package opentera.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import opentera.config.Config;
import opentera.config.DoubleOption;
import opentera.module.Category;
import opentera.module.ClickGui;
import opentera.module.Module;
import opentera.util.GuiUtils;
import opentera.util.ModuleUtils;

public final class ClickGuiState {
    public static float width = Theme.BASE_WIDTH;
    public static float height = Theme.BASE_HEIGHT;
    public static float scale = 1;
    private static float originX;
    private static float originY;
    private static float windowScale = 1;

    private static final List<GuiWindow> panels = new ArrayList<>();
    static ClickGui module;
    static Palette palette;
    private static DoubleOption paletteScale;
    public static ColorPicker colorPicker;
    static int topZ;
    public static final KeyCapture keyCapture = new KeyCapture();
    static Object pinnedRow;
    static Tooltip pinnedTooltip;
    static Tooltip hoverTooltip;
    private static final Set<String> collapsedGroups = new HashSet<>();
    private static final Map<Object, Float> animations = new HashMap<>();
    private static long lastFrame;
    private static float deltaMillis;

    private ClickGuiState() {
    }

    public static void updateResolution() {
        Minecraft client = Minecraft.getMinecraft();
        ScaledResolution resolution = new ScaledResolution(client);
        double limit = Math.min(Theme.MAX_WIDTH / Theme.BASE_WIDTH, Theme.MAX_HEIGHT / Theme.BASE_HEIGHT);
        double fit = Math.min(client.displayWidth / Theme.BASE_WIDTH, client.displayHeight / Theme.BASE_HEIGHT);
        double pixelsPerUnit = Math.max(1.0e-4, Math.min(limit, fit));
        scale = (float) (pixelsPerUnit / (client.displayWidth / resolution.getScaledWidth_double()));
        width = resolution.getScaledWidth() / scale;
        height = resolution.getScaledHeight() / scale;
        GuiUtils.setUnitsPerPixel(1 / pixelsPerUnit);
    }

    public static void bind(ClickGui module) {
        ClickGuiState.module = module;
        setPaletteScaleOption(module.getScale());
        Theme.setAccentOption(module.getAccent());
    }

    public static void setPaletteScaleOption(DoubleOption option) {
        paletteScale = option;
    }

    static float paletteScale() {
        return paletteScale == null ? 1 : (float) paletteScale.get();
    }

    public static void prepare() {
        prepare(ModuleUtils.modules(), ModuleUtils.config(), Palette::new, CategoryPanel::new);
    }

    static void prepare(List<? extends Module> modules, Config config,
            Supplier<Palette> createPalette, Function<Category, GuiWindow> createPanel) {
        updateResolution();
        if (palette == null) palette = createPalette.get();
        if (panels.isEmpty()) {
            for (Category category : categories(modules, config)) {
                panels.add(createPanel.apply(category));
            }
            resetLayout();
        }
        for (GuiWindow panel : panels) panel.clampToScreen();
        palette.clampToScreen();
    }

    static List<Category> categories(List<? extends Module> modules, Config config) {
        List<Category> categories = new ArrayList<>();
        for (Module module : modules) {
            if (!ModuleUtils.hasOptions(config.getModule(module.getName()))) continue;
            Category category = module.getCategory();
            if (category != null && !categories.contains(category)) categories.add(category);
        }
        categories.sort(new CategoryOrder());
        return categories;
    }

    public static void resetLayout() {
        updateResolution();
        int count = Math.max(1, panels.size());
        float panelWidth = Math.min(Theme.PANEL_WIDTH,
                Math.round((width - 2 * Theme.PANEL_MARGIN - Theme.PANEL_GAP * (count - 1)) / count));
        topZ = 0;
        for (int i = 0; i < panels.size(); i++) {
            GuiWindow panel = panels.get(i);
            panel.place(Theme.PANEL_MARGIN + i * (panelWidth + Theme.PANEL_GAP), Theme.PANEL_TOP, panelWidth);
            panel.bringToFront();
        }
        if (palette != null) {
            palette.place(Math.round((width - Theme.PALETTE_WIDTH * palette.getScale()) / 2), 210, Theme.PALETTE_WIDTH);
            palette.bringToFront();
        }
    }

    static void setTransform(float x, float y, float scale) {
        originX = x;
        originY = y;
        windowScale = scale;
    }

    public static float screenX(double x) {
        return (float) (originX + (x - originX) * windowScale);
    }

    public static float screenY(double y) {
        return (float) (originY + (y - originY) * windowScale);
    }

    public static List<GuiWindow> windows(boolean descending) {
        List<GuiWindow> windows = new ArrayList<>(panels);
        if (palette != null && palette.isOpen()) windows.add(palette);
        windows.sort(new WindowOrder());
        if (descending) Collections.reverse(windows);
        return windows;
    }

    public static void showModule(Module module) {
        clearTooltip();
        palette.openModule(module);
        palette.bringToFront();
    }

    public static void clearTooltip() {
        pinnedRow = null;
        pinnedTooltip = null;
        hoverTooltip = null;
    }

    public static Tooltip getTooltip() {
        return hoverTooltip != null ? hoverTooltip : pinnedTooltip;
    }

    public static void beginFrame() {
        long now = Minecraft.getSystemTime();
        deltaMillis = lastFrame == 0 ? 0 : Math.min(200L, now - lastFrame);
        lastFrame = now;
        pinnedTooltip = null;
        hoverTooltip = null;
    }

    public static float getDeltaMillis() {
        return deltaMillis;
    }

    public static void resetAnimation(Object key) {
        animations.put(key, 0f);
        lastFrame = 0;
    }

    public static float animate(Object key, boolean on) {
        float value = animations.getOrDefault(key, on ? 1f : 0f);
        value = GuiUtils.clamp(value + (on ? 1 : -1) * (deltaMillis / Theme.ANIMATION_MILLIS), 0, 1);
        animations.put(key, value);
        return value;
    }

    public static String groupKey(Module module, String group) {
        return module.getName() + '\0' + group;
    }

    public static boolean isCollapsed(Module module, String group) {
        return collapsedGroups.contains(groupKey(module, group));
    }

    public static void toggleGroup(Module module, String group) {
        String key = groupKey(module, group);
        if (!collapsedGroups.remove(key)) collapsedGroups.add(key);
        clearTooltip();
    }
}

final class CategoryOrder implements Comparator<Category> {
    @Override
    public int compare(Category first, Category second) {
        int order = Integer.compare(first.getOrder(), second.getOrder());
        return order != 0 ? order : first.getName().compareTo(second.getName());
    }
}

final class WindowOrder implements Comparator<GuiWindow> {
    @Override
    public int compare(GuiWindow first, GuiWindow second) {
        return Integer.compare(first.getZIndex(), second.getZIndex());
    }
}
