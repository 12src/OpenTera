package opentera.module.combat;

import net.minecraft.util.AxisAlignedBB;
import opentera.config.BooleanOption;
import opentera.config.ColorOption;
import opentera.config.DoubleOption;
import opentera.event.render.RenderWorldEvent;
import opentera.render.WorldRenderUtils;

final class TargetEsp {
    private final KillAura aura;
    private final BooleanOption enabled;
    private final ColorOption fill;
    private final ColorOption outline;
    private final DoubleOption width;

    TargetEsp(KillAura aura, BooleanOption enabled, ColorOption fill, ColorOption outline, DoubleOption width) {
        this.aura = aura;
        this.enabled = enabled;
        this.fill = fill;
        this.outline = outline;
        this.width = width;
    }

    void render(RenderWorldEvent event) {
        if (!enabled.get() || aura.target() == null) return;
        AxisAlignedBB bounds = WorldRenderUtils.bounds(aura.target(), event.getPartialTicks());
        WorldRenderUtils.fill(bounds, fill.get());
        WorldRenderUtils.outline(bounds, width.get(), outline.get());
    }
}
