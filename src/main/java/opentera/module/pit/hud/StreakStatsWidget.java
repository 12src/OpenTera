package opentera.module.pit.hud;

import java.util.Locale;
import java.util.concurrent.TimeUnit;
import opentera.config.BooleanOption;
import opentera.render.font.TeraFont;
import opentera.ui.Theme;
import opentera.ui.Widget;

public class StreakStatsWidget extends Widget {
    private static final String[] LABELS = {"Duration", "", "Kills", "Assists", "", "XP", "Gold"};
    private static final int[] COLORS = {0xffffff55, 0, 0xff55ff55, 0xff55ff55, 0, 0xff55ffff, 0xffffaa00};
    private final StreakStatsHud stats;

    public StreakStatsWidget(BooleanOption vanilla, StreakStatsHud stats) {
        super(vanilla, 12);
        this.stats = stats;
    }

    @Override
    public String name() {
        return "StreakStats";
    }

    private String duration() {
        long millis = stats.durationMillis();
        if (millis < 0) return "N/A";
        return String.format("%02d:%02d:%02d", TimeUnit.MILLISECONDS.toHours(millis),
                TimeUnit.MILLISECONDS.toMinutes(millis) % 60, TimeUnit.MILLISECONDS.toSeconds(millis) % 60);
    }

    private String[] values() {
        return new String[] {duration(), "", Integer.toString(stats.getKills()), Integer.toString(stats.getAssists()),
                "", stats.getXp() + "XP", String.format(Locale.ROOT, "%,.2f", stats.getGold()) + "g"};
    }

    private float widest(String[] column) {
        float width = 0;
        for (String value : column) width = Math.max(width, font().width(value));
        return width;
    }

    @Override
    public float width() {
        return 22 + widest(LABELS) + 12 + widest(values());
    }

    @Override
    public float height() {
        return 22 + LABELS.length * font().height() + (LABELS.length - 1) * 4;
    }

    @Override
    public void draw(float x, float y) {
        panel(x, y, width(), height());
        TeraFont font = font();
        String[] values = values();
        float rightColumn = x + 11 + widest(LABELS) + 12;
        float top = y + 11;
        for (int i = 0; i < LABELS.length; i++) {
            font.draw(LABELS[i], x + 11, top, Theme.TEXT);
            font.draw(values[i], rightColumn, top, COLORS[i]);
            top += font.height() + 4;
        }
    }
}
