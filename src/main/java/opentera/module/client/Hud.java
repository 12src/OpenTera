package opentera.module.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.render.RenderHudEvent;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.render.GuiViewport;
import opentera.ui.WidgetEditScreen;
import opentera.ui.WidgetUtils;

public class Hud implements Module {
    private static final Minecraft CLIENT = Minecraft.getMinecraft();

    @Override
    public String getName() {
        return "HUD";
    }

    @Override
    public Category getCategory() {
        return Category.CLIENT;
    }

    @Override
    public String getDescription() {
        return "Draws the client's on-screen widgets and lets you place them";
    }

    @Override
    public void init(ModuleConfig config) {
        ModuleConfigGroup widgets = config.getOrCreateGroup("Widgets");
        WidgetUtils.globalScale = widgets.addDouble("Scale", 1, 0, 2, 2, "x",
                "How big every widget is drawn, on top of the scale it carries itself");
        widgets.addButton("Edit Positions", "Drag each widget to place it; where you drop it decides which corner it sticks to")
                .observe(() -> CLIENT.displayGuiScreen(new WidgetEditScreen()));
        widgets.addButton("Reset Positions", "Puts every widget back where it started").observe(WidgetUtils::resetPositions);
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, RenderHudEvent.class, this::onRender);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
    }

    public void onRender(RenderHudEvent event) {
        if (CLIENT.currentScreen instanceof WidgetEditScreen || CLIENT.gameSettings.showDebugInfo
                || CLIENT.gameSettings.keyBindPlayerList.isKeyDown()) return;
        GuiViewport.updateResolution();
        GlStateManager.pushMatrix();
        GlStateManager.scale(GuiViewport.scale(), GuiViewport.scale(), 1);
        WidgetUtils.render();
        GlStateManager.popMatrix();
    }
}
