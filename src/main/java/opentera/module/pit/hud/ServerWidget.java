package opentera.module.pit.hud;

import opentera.config.BooleanOption;
import opentera.render.GuiUtils;
import opentera.render.font.TeraFont;
import opentera.ui.Theme;
import opentera.ui.Widget;

public class ServerWidget extends Widget {
    private static final String[] LABELS = {"Total", "Active irons", "Active nons", "Mid irons", "Mid nons"};
    private static final float[] THRESHOLDS = {80, 40, 30, 20, 15};
    private final ServerHud server;

    public ServerWidget(BooleanOption vanilla, ServerHud server) {
        super(vanilla, 12);
        this.server = server;
    }

    @Override
    public String name() {
        return "Server";
    }

    @Override
    public float width() {
        return 190;
    }

    @Override
    public float height() {
        return 22 + LABELS.length * font().height() + (LABELS.length - 1) * 4;
    }

    @Override
    public void draw(float x, float y) {
        panel(x, y, width(), height());
        TeraFont font = font();
        int[] values = server.counts();
        float top = y + 11;
        for (int i = 0; i < LABELS.length; i++) {
            String value = Integer.toString(values[i]);
            font.draw(LABELS[i], x + 11, top, Theme.TEXT);
            font.draw(value, x + width() - 11 - font.width(value), top, GuiUtils.redToGreen(values[i] / THRESHOLDS[i]));
            top += font.height() + 4;
        }
    }
}
