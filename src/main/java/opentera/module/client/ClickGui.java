package opentera.module.client;

import net.minecraft.client.Minecraft;
import opentera.config.BooleanOption;
import opentera.config.ColorOption;
import opentera.config.DoubleOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.client.ClientTickStartEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.ui.ClickGuiScreen;
import opentera.ui.ClickGuiState;
import opentera.ui.Theme;
import org.lwjgl.input.Keyboard;

public class ClickGui implements Module {
    private static final Minecraft CLIENT = Minecraft.getMinecraft();

    private BooleanOption autoSave;
    private DoubleOption scale;
    private ColorOption accent;

    @Override
    public String getName() {
        return "ClickGUI";
    }

    @Override
    public Category getCategory() {
        return Category.CLIENT;
    }

    @Override
    public String getDescription() {
        return "Opens this settings overlay";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup general = config.getOrCreateGroup("General");
        autoSave = general.addBoolean("Auto Save", true,
                "Whether closing this screen or the widget editor writes the current config to disk");
        scale = general.addDouble("Scale", 1, 0.5, 2, 2, "x",
                "How big the search and options palette is drawn");
        accent = config.getOrCreateGroup("Colors").addColor("Accent", Theme.DEFAULT_ACCENT,
                "Highlight color for switches, borders, sliders and the active row tint");
        ClickGuiState.bind(this);
        ModuleToggle.register(config, false, Keyboard.KEY_RSHIFT, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        if (CLIENT.theWorld == null) return;
        EventBus events = EventBus.CLIENT;
        events.register(this, ClientTickStartEvent.class, tick -> {
            events.unregister(this);
            if (CLIENT.theWorld != null) CLIENT.displayGuiScreen(new ClickGuiScreen());
        });
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
        if (CLIENT.currentScreen instanceof ClickGuiScreen) CLIENT.displayGuiScreen(null);
    }

    public BooleanOption getAutoSave() {
        return autoSave;
    }

    public DoubleOption getScale() {
        return scale;
    }

    public ColorOption getAccent() {
        return accent;
    }
}
