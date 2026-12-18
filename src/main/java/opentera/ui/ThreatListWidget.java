package opentera.ui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.network.NetworkPlayerInfo;
import opentera.config.BooleanOption;
import opentera.module.pit.ThreatListHud;
import opentera.util.GuiUtils;
import opentera.util.HypixelUtils;

public final class ThreatListWidget extends Widget {
    private final ThreatListHud hud;
    private final int group;
    private final String id;
    private final float[] widths = new float[7];
    private final List<ThreatListRow> rows = new ArrayList<>();
    private List<NetworkPlayerInfo> entries;
    private static final String EMPTY = "There are no threats.";
    private String title;
    private boolean editing;
    private float width;

    public ThreatListWidget(ThreatListHud hud, int group, String id, BooleanOption vanilla) {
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
        List<NetworkPlayerInfo> next = hud.rows(group);
        boolean editor = Minecraft.getMinecraft().currentScreen instanceof WidgetEditScreen;
        if (next == entries && editor == editing) return;
        editing = editor;
        entries = next;
        rows.clear();
        Arrays.fill(widths, 0);
        title = hud.title(group);
        if (!title.isEmpty()) title += " §7(" + entries.size() + ")";
        width = title.isEmpty() ? 0 : font().width(title);
        Map<UUID, EntityOtherPlayerMP> players = HypixelUtils.playersById();
        if (entries.isEmpty()) {
            width = editing ? Math.max(width, font().width(EMPTY)) : 0;
            return;
        }
        for (NetworkPlayerInfo info : entries) {
            EntityOtherPlayerMP player = players.get(info.getGameProfile().getId());
            float distance = player == null ? 54 : Minecraft.getMinecraft().getRenderViewEntity().getDistanceToEntity(player);
            String[] cells = hud.columns(info, player);
            rows.add(new ThreatListRow(cells, GuiUtils.redToGreen(distance / 54)));
            for (int i = 0; i < cells.length; i++) widths[i] = Math.max(widths[i], font().width(cells[i]));
        }
        for (ThreatListRow row : rows) {
            float total = 0;
            for (int i = 0; i < widths.length; i++) {
                float cell = hud.aligned() ? widths[i] : font().width(row.columns()[i]);
                if (cell > 0) total += cell + 12;
            }
            width = Math.max(width, total - 12);
        }
    }

    @Override
    public float width() {
        measure();
        return width == 0 ? 0 : width + 22;
    }

    @Override
    public float height() {
        measure();
        if (width == 0) return 0;
        int count = Math.max(1, rows.size()) + (title.isEmpty() ? 0 : 1);
        return count == 0 ? 0 : 18 + count * (font().height() + 4);
    }

    @Override
    public void draw(float x, float y) {
        measure();
        if (width == 0) return;
        panel(x, y, width(), height());
        y += 11;
        if (!title.isEmpty()) {
            font().draw(title, x + 11, y, Theme.TEXT);
            y += font().height() + 4;
        }
        if (rows.isEmpty()) font().draw(EMPTY, x + 11, y, 0x61FFFFFF);
        for (ThreatListRow row : rows) {
            float cursor = x + 11;
            for (int i = 0; i < widths.length; i++) {
                String text = row.columns()[i];
                float cell = hud.aligned() ? widths[i] : font().width(text);
                if (cell == 0) continue;
                font().draw(text, cursor, y, i == 4 ? row.distanceColor() : i == 6 ? Theme.COUNT : Theme.TEXT);
                cursor += cell + 12;
            }
            y += font().height() + 4;
        }
    }
}
