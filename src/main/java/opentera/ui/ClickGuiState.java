package opentera.ui;

import java.io.IOException;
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
import opentera.config.Config;
import opentera.config.ConfigStore;
import opentera.config.ModuleConfig;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.Modules;
import opentera.module.client.ClickGui;
import opentera.render.GuiUtils;
import opentera.render.GuiViewport;
import org.apache.logging.log4j.Logger;

public final class ClickGuiState {
    private static final float ANIMATION_MILLIS = 180;
    private static final List<GuiWindow> panels = new ArrayList<>();
    static ClickGui module;
    static Palette palette;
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

    public static void bind(ClickGui module) {
        ClickGuiState.module = module;
        Theme.setAccentOption(module.getAccent());
    }

    static void saveIfEnabled(Logger logger) {
        if (!module.getAutoSave().get()) return;
        ConfigStore store = Modules.store();
        try {
            store.save(Modules.config(), store.getActiveName());
        } catch (IOException failure) {
            logger.error("Failed to save default config", failure);
        }
    }

    static float paletteScale() {
        return module == null ? 1 : (float) module.getScale().get();
    }

    public static void prepare() {
        prepare(Modules.all(), Modules.config(), Palette::new, CategoryPanel::new);
    }

    static void prepare(List<? extends Module> modules, Config config,
            Supplier<Palette> createPalette, Function<Category, GuiWindow> createPanel) {
        GuiViewport.updateResolution();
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
            ModuleConfig settings = config.getModule(module.getName());
            if (settings == null || !settings.hasOptions()) continue;
            Category category = module.getCategory();
            if (category != null && !categories.contains(category)) categories.add(category);
        }
        categories.sort(Comparator.comparingInt(Category::getOrder).thenComparing(Category::getName));
        return categories;
    }

    public static void resetLayout() {
        GuiViewport.updateResolution();
        int count = Math.max(1, panels.size());
        float gap = 16;
        float panelWidth = Math.min(260f,
                Math.round((GuiViewport.width() - 2 * Theme.PANEL_MARGIN - gap * (count - 1)) / count));
        topZ = 0;
        for (int i = 0; i < panels.size(); i++) {
            GuiWindow panel = panels.get(i);
            panel.place(Theme.PANEL_MARGIN + i * (panelWidth + gap), 82, panelWidth);
            panel.bringToFront();
        }
        if (palette != null) {
            float paletteWidth = 486;
            float left = (GuiViewport.width() - paletteWidth * palette.getScale()) / 2;
            palette.place(Math.round(left), 210, paletteWidth);
            palette.bringToFront();
        }
    }

    public static List<GuiWindow> windows(boolean descending) {
        List<GuiWindow> windows = new ArrayList<>(panels);
        if (palette != null && palette.isOpen()) windows.add(palette);
        windows.sort(Comparator.comparingInt(GuiWindow::getZIndex));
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
        value = GuiUtils.clamp(value + (on ? 1 : -1) * (deltaMillis / ANIMATION_MILLIS), 0, 1);
        animations.put(key, value);
        return value;
    }

    private static String groupKey(Module module, String group) {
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
