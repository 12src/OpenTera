package opentera.module.pit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.util.AxisAlignedBB;
import opentera.config.ColorOption;
import opentera.config.DoubleOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.event.EventBus;
import opentera.event.render.RenderWorldEvent;
import opentera.game.HypixelUtils;
import opentera.game.pit.PitEnchantmentType;
import opentera.game.pit.PitUtils;
import opentera.module.Category;
import opentera.module.Module;
import opentera.module.ModuleToggle;
import opentera.render.GuiUtils;
import opentera.render.WorldRenderUtils;

public class PodEsp implements Module {
    private DoubleOption width;
    private ColorOption podFill;
    private ColorOption podOutline;
    private ColorOption phoenixFill;
    private ColorOption phoenixOutline;

    @Override
    public String getName() {
        return "PodESP";
    }

    @Override
    public Category getCategory() {
        return Category.PIT;
    }

    @Override
    public String getDescription() {
        return "Marks the feet of players wearing Escape Pod or Phoenix pants";
    }

    @Override
    public void init(ModuleConfig config) {
        width = config.getOrCreateGroup("General").addDouble("Outline Width", 2, 1, 5, 1, " px",
                "How thick the edges of the box are");
        ModuleConfigGroup pod = config.getOrCreateGroup("Escape Pod");
        podFill = pod.addColor("Escape Pod Box Color", 0x600000FF, "Colour Escape Pod wearers are filled with");
        podOutline = pod.addColor("Escape Pod Outline Color", 0xFF0000FF, "Colour of the edges of the box");
        ModuleConfigGroup phoenix = config.getOrCreateGroup("Phoenix");
        phoenixFill = phoenix.addColor("Phoenix Box Color", 0x60FF0000, "Colour Phoenix wearers are filled with");
        phoenixOutline = phoenix.addColor("Phoenix Outline Color", 0xFFFF0000, "Colour of the edges of the box");
        ModuleToggle.register(config, true, 0, this::onEnable, this::onDisable);
    }

    public void onEnable() {
        EventBus.CLIENT.register(this, RenderWorldEvent.class, this::onRender);
    }

    public void onDisable() {
        EventBus.CLIENT.unregister(this);
    }

    public void onRender(RenderWorldEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        for (EntityOtherPlayerMP player : HypixelUtils.players()) {
            int fill;
            int outline;
            if (PitUtils.hasEnchantment(player, PitEnchantmentType.P_ESCAPE_POD)) {
                fill = podFill.get();
                outline = podOutline.get();
            } else if (PitUtils.hasEnchantment(player, PitEnchantmentType.P_PHOENIX)) {
                fill = phoenixFill.get();
                outline = phoenixOutline.get();
            } else {
                continue;
            }
            double opacity = 1 - GuiUtils.clamp(player.getDistanceSqToEntity(mc.getRenderViewEntity()) / 324.0, 0, 1);
            fill = GuiUtils.withAlpha(fill, (int) ((fill >>> 24) * opacity));
            outline = GuiUtils.withAlpha(outline, (int) ((outline >>> 24) * opacity));
            AxisAlignedBB bounds = WorldRenderUtils.bounds(player, event.getPartialTicks()).expand(0.1, 0, 0.1);
            AxisAlignedBB feet = new AxisAlignedBB(bounds.minX, bounds.minY, bounds.minZ,
                    bounds.maxX, bounds.minY + 1, bounds.maxZ);
            WorldRenderUtils.fill(feet, fill, GuiUtils.withAlpha(fill, 0));
            WorldRenderUtils.outline(feet, width.get(), outline, GuiUtils.withAlpha(outline, 0));
        }
    }
}
