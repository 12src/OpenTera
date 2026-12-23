package opentera.module.pit.hud;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import opentera.config.BooleanOption;
import opentera.game.pit.PitEnchantmentType;
import opentera.module.pit.tracking.VenomTimer;
import opentera.render.GuiUtils;
import opentera.render.font.TeraFont;
import opentera.ui.Widget;
import opentera.ui.WidgetEditScreen;

public final class VenomHitCounterWidget extends Widget {
    private static final String LABEL = PitEnchantmentType.P_COMBO_VENOM.getColor() + "§lVENOM";
    private final VenomTimer timer;
    private final BooleanOption showLabel;

    public VenomHitCounterWidget(VenomTimer timer, BooleanOption showLabel, BooleanOption vanilla) {
        super(vanilla, 12);
        this.timer = timer;
        this.showLabel = showLabel;
    }

    @Override
    public String name() {
        return "VenomHitCounter";
    }

    private boolean editing() {
        return Minecraft.getMinecraft().currentScreen instanceof WidgetEditScreen;
    }

    private int hits() {
        return editing() ? 2 : timer.hits();
    }

    private String counter() {
        return hits() + "/3";
    }

    private String time() {
        return String.format(Locale.ROOT, "%.1fs", (editing() ? 43 : timer.comboTicks()) / 20.0);
    }

    @Override
    public float width() {
        if (hits() == 0) return 0;
        float label = showLabel.get() ? font().width(LABEL) + 8 : 0;
        return 22 + label + font().width(counter()) + 8 + font().width(time());
    }

    @Override
    public float height() {
        return hits() == 0 ? 0 : 22 + font().height();
    }

    @Override
    public void draw(float x, float y) {
        if (hits() == 0) return;
        panel(x, y, width(), height());
        TeraFont font = font();
        float cursor = x + 11;
        if (showLabel.get()) {
            font.draw(LABEL, cursor, y + 11, 0xfff4f7fb);
            cursor += font.width(LABEL) + 8;
        }
        font.draw(counter(), cursor, y + 11, GuiUtils.redToGreen(hits() / 3f));
        cursor += font.width(counter()) + 8;
        font.draw(time(), cursor, y + 11, 0x61ffffff);
    }
}
