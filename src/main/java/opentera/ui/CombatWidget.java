package opentera.ui;

import java.util.Arrays;
import java.util.List;
import opentera.config.BooleanOption;
import opentera.font.TeraFont;
import opentera.module.visuals.CombatHud;
import opentera.module.visuals.CombatLine;

public final class CombatWidget extends Widget {
    private final CombatHud hud;
    private final int group;
    private final String id;
    private final float[] columns = new float[4];
    private List<CombatLine> lines;
    private float contentWidth;
    private TeraFont measuredFont;

    public CombatWidget(CombatHud hud, int group, String id, BooleanOption vanilla) {
        super(vanilla, 12);
        this.hud = hud;
        this.group = group;
        this.id = id;
    }

    @Override
    public String name() {
        return id;
    }

    private List<CombatLine> measure() {
        List<CombatLine> next = hud.rows(group);
        TeraFont font = font();
        if (lines == next && measuredFont == font) return lines;
        measuredFont = font;
        lines = next;
        Arrays.fill(columns, 0);
        for (CombatLine line : lines) {
            int index = line.getGroup();
            columns[index] = Math.max(columns[index], font.width(line.getLabel()) + font.width(line.getSuffix()));
        }
        contentWidth = 0;
        for (CombatLine line : lines) {
            float width = labelWidth(line, font);
            if (line.getValue() != null) {
                width = width + font.width(" - ") + font.width(line.getValue()) + font.width(line.getUnit());
            }
            contentWidth = Math.max(contentWidth, width);
        }
        return lines;
    }

    private float labelWidth(CombatLine line, TeraFont font) {
        return line.getGroup() == 0 ? font.width(line.getLabel()) + font.width(line.getSuffix())
                : columns[line.getGroup()];
    }

    @Override
    public float width() {
        return measure().isEmpty() ? 0 : 22 + contentWidth;
    }

    @Override
    public float height() {
        int count = measure().size();
        return count == 0 ? 0 : 22 + count * measuredFont.height() + (count - 1) * 4;
    }

    @Override
    public void draw(float x, float y) {
        List<CombatLine> rows = measure();
        if (rows.isEmpty()) return;
        panel(x, y, width(), height());
        TeraFont font = font();
        x += 11;
        y += 11;
        for (CombatLine line : rows) {
            float cursor = font.draw(line.getLabel(), x, y, Theme.TEXT);
            font.draw(line.getSuffix(), cursor, y, line.getSuffixColor());
            if (line.getValue() != null) {
                cursor = font.draw(" - ", x + labelWidth(line, font), y, Theme.COUNT);
                cursor = font.draw(line.getValue(), cursor, y, line.getColor());
                font.draw(line.getUnit(), cursor, y, Theme.COUNT);
            }
            y += font.height() + 4;
        }
    }
}
