package opentera.ui;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import opentera.config.BooleanOption;
import opentera.font.TeraFont;
import opentera.module.pit.VenomTimer;
import opentera.util.GuiUtils;

public final class VenomHitCounterWidget extends Widget {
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

    private String time() {
        return String.format(Locale.ROOT, "%.1fs", (editing() ? 43 : timer.comboTicks()) / 20.0);
    }

    @Override
    public float width() {
        if (hits() == 0) return 0;
        float label = showLabel.get() ? font().width("VENOM") + 8 : 0;
        return 22 + label + font().width(hits() + "/3") + 8 + font().width(time());
    }

    @Override
    public float height() {
        return hits() == 0 ? 0 : 22 + font().height();
    }

    @Override
    public void draw(float x, float y) {
        int count = hits();
        if (count == 0) return;
        panel(x, y, width(), height());
        TeraFont font = font();
        float cursor = x + 11;
        if (showLabel.get()) {
            font.draw("VENOM", cursor, y + 11, 0xfff4f7fb);
            cursor += font.width("VENOM") + 8;
        }
        String text = count + "/3";
        font.draw(text, cursor, y + 11, GuiUtils.redToGreen(count / 3f));
        font.draw(time(), cursor + font.width(text) + 8, y + 11, 0x61ffffff);
    }
}
