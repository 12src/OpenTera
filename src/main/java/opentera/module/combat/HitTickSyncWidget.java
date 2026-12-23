package opentera.module.combat;

import java.util.Locale;
import opentera.config.BooleanOption;
import opentera.render.GuiUtils;
import opentera.render.font.TeraFont;
import opentera.ui.Theme;
import opentera.ui.Widget;

public final class HitTickSyncWidget extends Widget {
    private static final String[] LABELS = {"Status", "Ping", "Margin", "On time"};
    private final HitTickSync sync;

    public HitTickSyncWidget(HitTickSync sync, BooleanOption vanilla) {
        super(vanilla, 12);
        this.sync = sync;
    }

    @Override
    public String name() {
        return "HitTickSync";
    }

    @Override
    public float width() {
        float width = 0;
        for (String label : LABELS) width = Math.max(width, font().width(label));
        return 22 + width + 16 + font().width("Calibrating");
    }

    @Override
    public float height() {
        return 22 + LABELS.length * font().height() + (LABELS.length - 1) * 4;
    }

    @Override
    public void draw(float x, float y) {
        float width = width();
        panel(x, y, width, height());
        double rate = sync.onTimeRate();
        String[] values = {sync.state(),
                sync.hasEstimate() ? String.format(Locale.ROOT, "%.0f ms", sync.estimatedMillis()) : "—",
                String.format(Locale.ROOT, "%.1f ms", sync.marginMillis()),
                Double.isNaN(rate) ? "—" : String.format(Locale.ROOT, "%.0f%%", 100 * rate)};
        int[] colors = {sync.hasEstimate() ? GuiUtils.redToGreen(sync.isSynced() ? 1 : 0.5f) : Theme.COUNT,
                Theme.GRAY, Theme.GRAY, Double.isNaN(rate) ? Theme.COUNT : GuiUtils.redToGreen((float) rate)};
        TeraFont font = font();
        y += 11;
        for (int i = 0; i < LABELS.length; i++) {
            font.draw(LABELS[i], x + 11, y, Theme.TEXT);
            font.draw(values[i], x + width - 11 - font.width(values[i]), y, colors[i]);
            y += font.height() + 4;
        }
    }
}
