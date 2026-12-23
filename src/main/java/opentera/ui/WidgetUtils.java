package opentera.ui;

import java.util.ArrayList;
import java.util.List;
import opentera.config.Anchor;
import opentera.config.BooleanOption;
import opentera.config.DoubleOption;
import opentera.config.ModuleConfig;
import opentera.config.ModuleConfigGroup;
import opentera.config.PositionOption;
import opentera.render.GuiViewport;

public class WidgetUtils {
    private static final int MAX_DEPTH = 4;
    private static final int[][] PAIRS = {{0, 0}, {1, 1}, {2, 2}, {0, 2}, {2, 0}};
    private static final List<Widget> registered = new ArrayList<>();
    static final List<Widget> visible = new ArrayList<>();
    public static DoubleOption globalScale;

    public static void show(Widget widget) {
        visible.add(widget);
    }

    public static void hide(Widget widget) {
        visible.remove(widget);
    }

    public static void register(ModuleConfig config, ModuleConfigGroup group, Widget widget,
                                Anchor anchor, float x, float y) {
        register(config, group, widget, null, null, anchor, x, y, false);
    }

    public static void register(ModuleConfig config, ModuleConfigGroup group, Widget widget,
                                String reference, Anchor refAnchor, Anchor anchor, float x, float y,
                                boolean transparent) {
        BooleanOption hide = group.addBoolean("Hide Background", transparent,
                "Whether to draw " + widget.name() + " without its panel behind it");
        BooleanOption rounded = group.addBoolean("Rounded Corners", true,
                "Whether the panel behind " + widget.name() + " has rounded corners");
        group.addBoolean("Drop Shadow", true, "Whether the panel behind " + widget.name() + " casts a shadow");
        BooleanOption shadow = widget.vanillaOption() == null ? null :
                group.addBoolean("Text Shadow", hide.getPreset() && widget.vanillaOption().getPreset(),
                        "Whether to draw " + widget.name() + " with a drop shadow behind its text");
        DoubleOption scale = group.addDouble("Scale", 1, 0, 2, 2, "x", "How big " + widget.name() + " is drawn");
        widget.configure(hide, rounded, scale, shadow);
        registerPosition(config, widget, reference, refAnchor, anchor, x, y);
    }

    public static BooleanOption registerSeparate(ModuleConfig config, Widget parent, Widget widget, String name,
                                                 Anchor refAnchor, float x, float y) {
        BooleanOption separate = config.getOrCreateGroup("Widgets").addBoolean("Separate " + name, false,
                "Whether to draw " + name + " in a widget of its own");
        separate.observe(value -> {
            if (!visible.contains(parent)) return;
            if (value) show(widget);
            else hide(widget);
        });
        widget.shareStyle(parent);
        registerPosition(config, widget, parent.name(), refAnchor, Anchor.TOP_LEFT, x, y);
        return separate;
    }

    private static void registerPosition(ModuleConfig config, Widget widget, String reference,
                                         Anchor refAnchor, Anchor anchor, float x, float y) {
        widget.setPosition(config.getOrCreateGroup("Positions").addPosition(widget.name(), reference,
                refAnchor, anchor, x, y, "Where " + widget.name() + " sits on the screen"));
        registered.add(widget);
    }

    private static Widget reference(PositionOption position) {
        if (position.getReference() != null) {
            for (Widget widget : registered) {
                if (widget.name().equals(position.getReference())) return widget;
            }
        }
        return null;
    }

    public static float screenX(Widget widget) {
        return coordinate(widget, true, 0);
    }

    public static float screenY(Widget widget) {
        return coordinate(widget, false, 0);
    }

    private static float coordinate(Widget widget, boolean horizontal, int depth) {
        PositionOption pos = widget.position();
        Widget parent = depth < MAX_DEPTH ? reference(pos) : null;
        float origin = parent == null ? 0 : coordinate(parent, horizontal, depth + 1);
        float span = size(parent, horizontal);
        Anchor target = parent == null ? pos.getAnchor() : pos.getRefAnchor();
        return origin + span * fraction(target, horizontal)
                - size(widget, horizontal) * fraction(pos.getAnchor(), horizontal)
                + (horizontal ? pos.getX() : pos.getY());
    }

    private static float fraction(Anchor anchor, boolean horizontal) {
        return horizontal ? anchor.getX() : anchor.getY();
    }

    private static float size(Widget widget, boolean horizontal) {
        if (widget == null) return horizontal ? GuiViewport.width() : GuiViewport.height();
        // Hidden widgets still anchor their neighbours, but occupy no space.
        if (!visible.contains(widget)) return 0;
        return horizontal ? widget.scaledWidth() : widget.scaledHeight();
    }

    public static void place(Widget widget, Anchor anchor, float x, float y) {
        widget.position().set(anchor,
                x - (GuiViewport.width() - widget.scaledWidth()) * anchor.getX(),
                y - (GuiViewport.height() - widget.scaledHeight()) * anchor.getY());
    }

    public static Widget nearest(Widget widget, float x, float y) {
        Widget closest = null;
        float distance = 24;
        for (Widget other : visible) {
            if (other == widget || dependsOn(other, widget)) continue;
            float gap = Math.max(gap(x, widget.scaledWidth(), screenX(other), other.scaledWidth()),
                    gap(y, widget.scaledHeight(), screenY(other), other.scaledHeight()));
            if (gap > distance) continue;
            closest = other;
            distance = gap;
        }
        return closest;
    }

    private static boolean dependsOn(Widget other, Widget widget) {
        for (int i = 0; other != null && i <= MAX_DEPTH; i++) {
            if (other == widget) return true;
            other = reference(other.position());
        }
        return false;
    }

    private static float gap(float start, float size, float other, float otherSize) {
        return Math.max(0, Math.max(other - (start + size), start - (other + otherSize)));
    }

    public static void attach(Widget widget, Widget other, float x, float y) {
        float left = screenX(other);
        float top = screenY(other);
        int[] column = closestPair(x, widget.scaledWidth(), left, other.scaledWidth());
        int[] row = closestPair(y, widget.scaledHeight(), top, other.scaledHeight());
        widget.position().set(other.name(), Anchor.at(column[0], row[0]), Anchor.at(column[1], row[1]),
                offset(x, widget.scaledWidth(), left, other.scaledWidth(), column),
                offset(y, widget.scaledHeight(), top, other.scaledHeight(), row));
    }

    private static int[] closestPair(float start, float size, float other, float otherSize) {
        int[] best = PAIRS[0];
        for (int[] pair : PAIRS) {
            if (Math.abs(offset(start, size, other, otherSize, pair))
                    < Math.abs(offset(start, size, other, otherSize, best))) best = pair;
        }
        return best;
    }

    private static float offset(float start, float size, float other, float otherSize, int[] pair) {
        return start - (other + otherSize * (pair[0] * 0.5f) - size * (pair[1] * 0.5f));
    }

    public static void resetPositions() {
        for (Widget widget : registered) widget.position().parse(null);
    }

    public static void render() {
        for (Widget widget : visible) widget.render(screenX(widget), screenY(widget));
    }
}
