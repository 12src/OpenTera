package opentera.module.pit.hud;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.network.NetworkPlayerInfo;
import opentera.config.BooleanOption;
import opentera.game.HypixelUtils;
import opentera.game.pit.PitUtils;
import opentera.render.GuiUtils;
import opentera.render.font.TeraFont;
import opentera.ui.Theme;
import opentera.ui.Widget;
import opentera.ui.WidgetEditScreen;

public final class ThreatListWidget extends Widget {
    private static final int DISTANCE = 4;
    private static final int DIRECTION = 5;
    private final ThreatListHud hud;
    private final int group;
    private final String id;
    private List<ThreatListRow> rows = Collections.emptyList();
    private List<NetworkPlayerInfo> entries;
    private static final String EMPTY = "There are no threats.";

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

    private List<ThreatListRow> rows() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return Collections.emptyList();
        List<NetworkPlayerInfo> next = hud.rows(group);
        if (next == entries) return rows;
        entries = next;
        rows = new ArrayList<>();
        Map<UUID, EntityOtherPlayerMP> players = HypixelUtils.playersById();
        for (NetworkPlayerInfo info : entries) {
            EntityOtherPlayerMP player = players.get(info.getGameProfile().getId());
            String[] cells = hud.columns(info, player);
            double distance = player == null ? 54 : player.getDistanceToEntity(mc.getRenderViewEntity());
            rows.add(new ThreatListRow(cells, GuiUtils.redToGreen((float) (distance / 54))));
        }
        return rows;
    }

    private float[] widths(List<ThreatListRow> rows) {
        float[] widths = new float[7];
        TeraFont font = font();
        float directionWidth = 0;
        for (String symbol : PitUtils.DIRECTIONS) directionWidth = Math.max(directionWidth, font.width(symbol));
        for (ThreatListRow row : rows) {
            for (int i = 0; i < widths.length; i++) {
                String text = row.columns()[i];
                widths[i] = i == DIRECTION && !text.isEmpty()
                        ? directionWidth : Math.max(widths[i], font.width(text));
            }
        }
        return widths;
    }

    private static float totalWidth(float[] widths) {
        float total = 0;
        for (float width : widths) {
            if (width <= 0) continue;
            if (total > 0) total += 12;
            total += width;
        }
        return total;
    }

    private static boolean hidden(List<ThreatListRow> rows) {
        return rows.isEmpty() && !(Minecraft.getMinecraft().currentScreen instanceof WidgetEditScreen);
    }

    private String title(List<ThreatListRow> rows) {
        String title = hud.title(group);
        return title.isEmpty() ? "" : title + " §7(" + rows.size() + ")";
    }

    @Override
    public float width() {
        List<ThreatListRow> rows = rows();
        if (hidden(rows)) return 0;
        float width;
        if (rows.isEmpty()) {
            width = font().width(EMPTY);
        } else if (hud.aligned()) {
            width = totalWidth(widths(rows));
        } else {
            width = 0;
            for (ThreatListRow row : rows) {
                width = Math.max(width, totalWidth(widths(Collections.singletonList(row))));
            }
        }
        String title = title(rows);
        if (!title.isEmpty()) width = Math.max(width, font().width(title));
        return 22 + width;
    }

    @Override
    public float height() {
        List<ThreatListRow> rows = rows();
        if (hidden(rows)) return 0;
        int count = Math.max(1, rows.size()) + (hud.title(group).isEmpty() ? 0 : 1);
        return 22 + count * font().height() + (count - 1) * 4;
    }

    @Override
    public void draw(float x, float y) {
        List<ThreatListRow> rows = rows();
        if (hidden(rows)) return;
        panel(x, y, width(), height());
        TeraFont font = font();
        y += 11;
        String title = title(rows);
        if (!title.isEmpty()) {
            font.draw(title, x + 11, y, Theme.TEXT);
            y += font.height() + 4;
        }
        if (rows.isEmpty()) {
            font.draw(EMPTY, x + 11, y, Theme.COUNT);
            return;
        }
        float[] shared = hud.aligned() ? widths(rows) : null;
        for (ThreatListRow row : rows) {
            float[] widths = shared == null ? widths(Collections.singletonList(row)) : shared;
            float cursor = x + 11;
            for (int i = 0; i < widths.length; i++) {
                String text = row.columns()[i];
                float cell = widths[i];
                if (cell <= 0) continue;
                float left = i == DISTANCE ? cursor + cell - font.width(text) : cursor;
                font.draw(text, left, y, i == DISTANCE ? row.distanceColor() : Theme.TEXT);
                cursor += cell + 12;
            }
            y += font.height() + 4;
        }
    }
}
