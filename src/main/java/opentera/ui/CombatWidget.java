package opentera.ui;

import java.util.Arrays;
import java.util.List;
import opentera.config.BooleanOption;
import opentera.module.visuals.CombatHud;
import opentera.module.visuals.CombatLine;

public final class CombatWidget extends Widget {
    private final CombatHud hud;
    private final int group;
    private final String id;
    private final float[] columns = new float[4];
    private List<CombatLine> lines;
    private float width;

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

    private void measure() {
        List<CombatLine> next = hud.rows(group);
        if (lines == next) return;
        lines = next;
        Arrays.fill(columns, 0);
        width = 0;
        for (CombatLine line : lines) {
            int index = line.getGroup();
            columns[index] = Math.max(columns[index], font().width(line.getLabel()) + font().width(line.getSuffix()));
        }
        for (CombatLine line : lines) {
            float value = font().width(" - ") + font().width(line.getValue()) + font().width(line.getUnit());
            width = Math.max(width, 22 + columns[line.getGroup()] + value);
        }
    }

    @Override
    public float width() {
        measure();
        return width;
    }

    @Override
    public float height() {
        measure();
        return lines.isEmpty() ? 0 : 18 + lines.size() * (font().height() + 4);
    }

    @Override
    public void draw(float x, float y) {
        measure();
        if (lines.isEmpty()) return;
        panel(x, y, width, height());
        x += 11;
        y += 11;
        for (CombatLine line : lines) {
            font().draw(line.getLabel(), x, y, Theme.TEXT);
            font().draw(line.getSuffix(), x + font().width(line.getLabel()), y, line.getSuffixColor());
            float cursor = x + columns[line.getGroup()];
            font().draw(" - ", cursor, y, Theme.COUNT);
            cursor += font().width(" - ");
            font().draw(line.getValue(), cursor, y, line.getColor());
            font().draw(line.getUnit(), cursor + font().width(line.getValue()), y, Theme.COUNT);
            y += font().height() + 4;
        }
    }
}
