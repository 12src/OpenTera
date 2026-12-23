package opentera.module.visuals;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import opentera.config.BooleanOption;
import opentera.render.GuiUtils;
import opentera.render.font.TeraFont;
import opentera.ui.Widget;

public class HealthWidget extends Widget {
    private final BooleanOption halve;

    public HealthWidget(BooleanOption halve, BooleanOption vanilla) {
        super(vanilla, 12);
        this.halve = halve;
    }

    @Override
    public String name() {
        return "Health";
    }

    private String format(float value) {
        return String.format(Locale.ROOT, "%.1f", halve.get() ? value / 2 : value);
    }

    @Override
    public float width() {
        EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
        if (player == null) return 0;
        String text = format(player.getHealth());
        if (player.getAbsorptionAmount() > 0) text += " + " + format(player.getAbsorptionAmount());
        return 16 + font().width(text);
    }

    @Override
    public float height() {
        return Minecraft.getMinecraft().thePlayer == null ? 0 : 16 + font().height();
    }

    @Override
    public void draw(float x, float y) {
        EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
        if (player == null) return;
        panel(x, y, width(), height());
        TeraFont font = font();
        float center = y + 8 + font.height() / 2;
        float max = player.getMaxHealth();
        float end = font.drawMiddle(format(player.getHealth()), x + 8, center,
                GuiUtils.redToGreen(max <= 0 ? 0 : player.getHealth() / max));
        if (player.getAbsorptionAmount() > 0) {
            font.drawMiddle(" + " + format(player.getAbsorptionAmount()), end, center, 0xffffaa00);
        }
    }
}
