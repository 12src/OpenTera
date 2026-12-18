package opentera.ui;

import java.util.Locale;
import opentera.config.BooleanOption;
import opentera.module.combat.HitTickSync;
import opentera.util.GuiUtils;

public final class HitTickSyncWidget extends Widget {
    private static final String[] LABELS = {"Status", "Delay", "Margin", "On time"};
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
        return 38 + width + font().width("Calibrating");
    }

    @Override
    public float height() {
        return 22 + LABELS.length * (font().height() + 4) - 4;
    }

    @Override
    public void draw(float x, float y) {
        double delay = sync.estimatedMillis();
        double rate = sync.onTimeRate();
        String[] values = {sync.state(), Double.isNaN(delay) ? "—" : String.format(Locale.ROOT, "%.0f ms", delay),
                String.format(Locale.ROOT, "%.1f ms", sync.marginMillis()),
                Double.isNaN(rate) ? "—" : String.format(Locale.ROOT, "%.0f%%", 100 * rate)};
        int idle = 0x61FFFFFF;
        int[] colors = {Double.isNaN(delay) ? idle : GuiUtils.redToGreen("Synced".equals(values[0]) ? 1 : 0.5f),
                0xFFDCE1EA, 0xFFDCE1EA, Double.isNaN(rate) ? idle : GuiUtils.redToGreen((float) rate)};
        float width = width();
        panel(x, y, width, height());
        for (int i = 0; i < LABELS.length; i++) {
            font().draw(LABELS[i], x + 11, y + 11, 0xFFF4F7FB);
            font().draw(values[i], x + width - 11 - font().width(values[i]), y + 11, colors[i]);
            y += font().height() + 4;
        }
    }
}
